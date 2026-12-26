package com.barganhe.conversation;

import com.barganhe.Barganhe;
import com.barganhe.Config;
import com.barganhe.ai.FishAudio;
import com.barganhe.ai.GeminiBrain;
import com.barganhe.ai.NegotiationBrain;
import com.barganhe.haggle.Request;
import com.barganhe.speech.Lines;
import com.barganhe.speech.VoiceCache;
import net.neoforged.fml.loading.FMLPaths;
import com.barganhe.haggle.HaggleRules;
import com.barganhe.haggle.GolemAlarm;
import com.barganhe.haggle.HaggleStore;
import com.barganhe.haggle.Insults;
import com.barganhe.haggle.Intimidation;
import com.barganhe.haggle.Weapon;
import com.barganhe.haggle.Weapons;
import com.barganhe.haggle.Mood;
import com.barganhe.haggle.Robbery;
import com.barganhe.honor.CreditService;
import com.barganhe.honor.CreditStore;
import com.barganhe.honor.Honor;
import com.barganhe.honor.HonorHostility;
import com.barganhe.honor.HonorService;
import com.barganhe.honor.HonorStore;
import com.barganhe.region.RegionalDialect;
import com.barganhe.voice.BarganheVoicePlugin;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Supplier;
import java.util.concurrent.ConcurrentHashMap;
import com.barganhe.audio.Audio;
import com.barganhe.network.OpenConfigPayload;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.trading.MerchantOffer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

public final class ConversationManager {
    private static final double MAX_DISTANCE = 7;
    private static final long IDLE_MILLIS = 90_000;
    private static final Map<UUID, Conversation> ACTIVE = new ConcurrentHashMap<>();
    private static volatile boolean warnedFishFallback;
    private static final long VOICE_WARNING_COOLDOWN = 5 * 60_000L;
    private static final Map<UUID, Long> LAST_VOICE_WARNING = new ConcurrentHashMap<>();
    private static VoiceCache voiceCache;
    private static int debtScan;

    /** Seguro para chamar de qualquer thread. */
    public static boolean isTalking(UUID player) {
        return ACTIVE.containsKey(player);
    }

    /** Falso enquanto o villager pensa ou fala. Seguro para qualquer thread. */
    public static boolean isListening(UUID player) {
        Conversation c = ACTIVE.get(player);
        return c != null && !c.thinking && System.currentTimeMillis() > c.deafUntil;
    }

    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof Villager villager) || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (HonorHostility.isHostile(player)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
            if (event.getHand() == InteractionHand.MAIN_HAND) {
                tell(player, "Os villagers estão fugindo de você por causa da sua honra baixa.");
            }
            return;
        }
        if (event.getHand() != InteractionHand.MAIN_HAND || !player.isShiftKeyDown()
                || !player.getMainHandItem().isEmpty()) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        toggle(player, villager);
    }

    private static void toggle(ServerPlayer player, Villager villager) {
        Conversation old = ACTIVE.get(player.getUUID());
        if (old != null && old.villager == villager) {
            end(player, "Conversa encerrada.");
            return;
        }
        if (villager.isBaby() || villager.isSleeping() || GolemAlarm.isFleeing(villager)) {
            tell(player, "Este villager não pode conversar agora.");
            return;
        }
        if (Config.apiKey().isEmpty()) {
            tell(player, "Falta a chave do Gemini em config/barganhe-common.toml (no servidor).");
            return;
        }
        BarganheVoicePlugin.reset(player.getUUID());
        ACTIVE.put(player.getUUID(), new Conversation(villager));
        tell(player, "Conversando com o " + name(villager) + ". Fale no microfone do chat de voz. "
                + "Shift + clique direito de novo para encerrar.");
        boolean fishVoice = "fish".equals(Config.voiceProvider()) && !Config.fishApiKey().isEmpty();
        tell(player, "O que você falar durante a conversa é enviado ao Google (Gemini)"
                + (fishVoice ? " e a resposta em voz ao Fish Audio." : "."));
        greet(player, ACTIVE.get(player.getUUID()));
    }

    private static void greet(ServerPlayer player, Conversation conversation) {
        Villager villager = conversation.villager;
        CreditService.penalizeIfOverdue(player, villager);
        RegionalDialect.Region region = region(villager);
        Lines.Situation situation;
        if (CreditService.isOverdue(player, villager)) situation = Lines.Situation.COBRANCA;
        else if (Config.HONOR_ENABLED.get() && Honor.isLow(HonorStore.get(player))) {
            situation = Lines.Situation.SAUDACAO_BAIXA_HONRA;
        } else if (region.hostileToOutsiders) situation = Lines.Situation.SAUDACAO_FORASTEIRO;
        else situation = Lines.Situation.SAUDACAO;
        String speech = line(villager, situation);
        conversation.remember("Villager: " + speech);
        say(player, conversation, speech, true, brain());
    }

    /** Fala captada pelo microfone (já no thread do servidor). */
    public static void onVoice(ServerPlayer player, byte[] wav) {
        submit(player, new NegotiationBrain.PlayerLine(wav, null));
    }

    private static void submit(ServerPlayer player, NegotiationBrain.PlayerLine line) {
        Conversation conversation = ACTIVE.get(player.getUUID());
        if (conversation == null) return;
        if (conversation.thinking) {
            if (line.text() != null) tell(player, "O villager ainda está pensando...");
            return;
        }
        conversation.thinking = true;
        player.displayClientMessage(Component.literal("O villager está pensando..."), true);
        conversation.lastActivity = System.currentTimeMillis();

        Villager villager = conversation.villager;
        // A arma e os sorteios são decididos agora, para a fala combinar com o que o jogo fará.
        Weapon weapon = Weapons.classify(player.getMainHandItem());
        boolean fleeRoll = player.getRandom().nextInt(100) < Config.GOLEM_CHANCE.get();
        boolean yieldRoll = player.getRandom().nextInt(100) < Config.THREAT_YIELD_CHANCE.get();
        HaggleRules rules = Config.rules();
        HaggleRules.Deal deal = rules.current(HaggleStore.load(villager, player.getUUID()), HaggleStore.today(villager));
        NegotiationBrain brain = brain();
        int honor = Config.HONOR_ENABLED.get() ? HonorStore.get(player) : 0;
        RegionalDialect.Region region = region(villager);
        boolean creditEligible = Config.HONOR_ENABLED.get() && !region.hostileToOutsiders
                && Honor.canGetCredit(honor, Config.HONOR_CREDIT_MIN.get());
        boolean lowHonor = Config.HONOR_ENABLED.get() && (Honor.isLow(honor) || HonorHostility.isHostile(player));
        NegotiationBrain.VillagerContext context = new NegotiationBrain.VillagerContext(
                profession(villager), Personality.trait(villager.getUUID()), trades(villager), deal.percent(),
                rules.roundsPerDay() - deal.roundsUsed(), List.copyOf(conversation.history), Config.LANGUAGE.get(),
                Robbery.robbedToday(villager), Intimidation.script(weapon, fleeRoll, yieldRoll), honor, creditEligible,
                lowHonor, region, Config.CANNED_LINES.get());

        MinecraftServer server = player.server;
        brain.reply(context, line).whenComplete((reply, error) -> server.execute(() -> {
            conversation.thinking = false;
            // A conversa pode ter acabado enquanto a IA respondia.
            if (ACTIVE.get(player.getUUID()) != conversation || !villager.isAlive()) return;
            if (error != null) {
                Barganhe.LOG.warn("Falha ao falar com o Gemini: {}", error.getMessage());
                tell(player, explain(error));
                return;
            }
            conversation.lastActivity = System.currentTimeMillis();
            answer(player, conversation, line, reply, brain, weapon, fleeRoll, yieldRoll);
        }));
    }

    private static void answer(ServerPlayer player, Conversation conversation, NegotiationBrain.PlayerLine line,
                               NegotiationBrain.Reply reply, NegotiationBrain brain,
                               Weapon weapon, boolean fleeRoll, boolean yieldRoll) {
        Villager villager = conversation.villager;
        String heard = line.text() != null ? line.text() : reply.heard();
        // Só ruído: não responde nem gasta rodada.
        if (heard.isBlank()) return;
        int honor = Config.HONOR_ENABLED.get() ? HonorStore.get(player) : 0;
        RegionalDialect.Region region = region(villager);
        boolean lowHonor = Config.HONOR_ENABLED.get() && (Honor.isLow(honor) || HonorHostility.isHostile(player));
        boolean intimidation = reply.mood() == Mood.AMEACADO || reply.mood() == Mood.ASSALTO;
        // Sob ameaça não se conversa sobre fiado nem despedida.
        Request request = intimidation ? Request.NENHUM : reply.request();

        HaggleRules rules = Config.rules();
        long today = HaggleStore.today(villager);
        HaggleRules.Deal before = rules.current(HaggleStore.load(villager, player.getUUID()), today);
        Intimidation outcome = Intimidation.of(reply.mood(), weapon, fleeRoll, yieldRoll);
        boolean overdue = CreditService.isOverdue(player, villager);
        boolean wantsDiscount = reply.mood() == Mood.CONVENCIDO || reply.mood() == Mood.AGRADADO;
        // Pedidos (fiado, pagar, tchau) não mexem no preço nem gastam rodada.
        boolean unchanged = request != Request.NENHUM || intimidation && !outcome.discount()
                || overdue && wantsDiscount;
        HaggleRules.Deal after = unchanged ? before
                : rules.apply(before, reply.mood(), today, honor, region.discountScale, region.offenseScale);
        HaggleStore.save(villager, player.getUUID(), after);

        CreditService.Result credit = switch (request) {
            case FIADO -> CreditService.take(player, villager, reply.item());
            case PAGAR -> CreditService.pay(player, villager);
            default -> null;
        };

        // Fiado, ameaça e despedida têm resultado decidido pelo jogo: a fala pronta nunca o contradiz.
        Lines.Situation situation = null;
        if (credit != null) situation = credit.situation();
        else if (request == Request.TCHAU) situation = Lines.Situation.DESPEDIDA;
        else if (overdue && wantsDiscount) situation = Lines.Situation.COBRANCA;
        else if (Config.CANNED_LINES.get() && intimidation) situation = situationFor(reply.mood(), outcome, before, rules);
        else if (reply.speech().isBlank()) situation = situationFor(reply.mood(), outcome, before, rules);

        boolean canned = situation != null;
        String speech = canned ? line(villager, situation) : reply.speech();
        if (reply.mood() == Mood.OFENDIDO || lowHonor) speech = Insults.ensure(speech, region);
        conversation.remember("Jogador: " + heard);
        conversation.remember("Villager: " + speech);

        player.sendSystemMessage(Component.literal("Você: " + heard).withStyle(ChatFormatting.GRAY));
        say(player, conversation, speech, canned, brain);
        if (credit != null) tell(player, credit.message());
        if (after.percent() != before.percent()) {
            String total = after.percent() == 0 ? "preço normal"
                    : after.percent() < 0 ? -after.percent() + "% de desconto" : after.percent() + "% mais caro";
            tell(player, (after.percent() < before.percent() ? "O preço melhorou: " : "O preço piorou: ") + total);
        }
        if (request == Request.NENHUM) react(villager, reply.mood());
        if (intimidation && !outcome.discount()) {
            tell(player, weapon == Weapon.NENHUMA ? "Ele não se intimidou: você está sem arma."
                    : "Ele não se intimidou com essa arma fraca.");
        }
        if (reply.mood() == Mood.ASSALTO && outcome.loot() != Intimidation.Loot.NADA && Config.ROBBERY.get()) {
            int given = Robbery.handOver(villager, player, outcome.loot());
            tell(player, given > 0 ? "O villager entregou itens!" : "Não sobrou nada para levar hoje.");
        }
        if (Config.HONOR_ENABLED.get()) {
            if (reply.mood() == Mood.AMEACADO) {
                HonorService.change(player, -Config.HONOR_THREAT_LOSS.get(), "Você ameaçou um villager");
            } else if (reply.mood() == Mood.ASSALTO) {
                HonorService.change(player, -Config.HONOR_ROBBERY_LOSS.get(), "Você assaltou um villager");
            }
        }
        if (outcome.callsGolem() && GolemAlarm.start(villager, player) != null) {
            end(player, "O villager fugiu para chamar um golem de ferro!");
        } else if (request == Request.TCHAU) {
            end(player, "Conversa encerrada.");
        }
    }

    private static Lines.Situation situationFor(Mood mood, Intimidation outcome, HaggleRules.Deal before,
                                                HaggleRules rules) {
        boolean closed = before.roundsUsed() >= rules.roundsPerDay();
        return switch (mood) {
            case AMEACADO -> outcome.discount() ? Lines.Situation.AMEACA_CEDE : Lines.Situation.AMEACA_RECUSA;
            case ASSALTO -> Lines.Situation.ASSALTO;
            case CONVENCIDO -> closed ? Lines.Situation.FECHADO : Lines.Situation.CONVENCIDO;
            case AGRADADO -> closed ? Lines.Situation.FECHADO : Lines.Situation.AGRADADO;
            case IRRITADO -> closed ? Lines.Situation.FECHADO : Lines.Situation.IRRITADO;
            case OFENDIDO -> closed ? Lines.Situation.FECHADO : Lines.Situation.OFENDIDO;
            case NEUTRO -> Lines.Situation.NEUTRO;
        };
    }

    private static String line(Villager villager, Lines.Situation situation) {
        return Lines.pick(situation, region(villager), new java.util.Random());
    }

    private static NegotiationBrain brain() {
        return new GeminiBrain(Config.apiKey(), Config.CHAT_MODEL.get(), Config.TTS_MODEL.get());
    }

    /** Legenda para quem está perto e, se ligada, a voz. */
    private static void say(ServerPlayer player, Conversation conversation, String speech, boolean canned,
                            NegotiationBrain brain) {
        Villager villager = conversation.villager;
        Component subtitle = Component.literal("<" + name(villager) + "> ").withStyle(ChatFormatting.GREEN)
                .append(Component.literal(speech).withStyle(ChatFormatting.WHITE));
        for (ServerPlayer nearby : ((ServerLevel) villager.level()).players()) {
            if (nearby == player || nearby.distanceTo(villager) <= 16) nearby.sendSystemMessage(subtitle);
        }
        if (!Config.VOICE_REPLY.get() || "nenhum".equals(Config.voiceProvider())) return;
        conversation.deafUntil = System.currentTimeMillis() + 20_000; // até a voz ficar pronta
        speak(player, speech, Personality.voice(villager.getUUID()), brain, canned).whenComplete((pcm, error) -> {
            if (error != null) Barganhe.LOG.warn("Falha na voz do villager: {}", error.getMessage());
            player.server.execute(() -> {
                if (error != null) warnVoice(player, "Não consegui gerar a voz; sigo só com legenda.");
                long duration = pcm == null ? 0 : BarganheVoicePlugin.play(villager, pcm);
                conversation.deafUntil = System.currentTimeMillis() + (duration == 0 ? 0 : duration + 600);
            });
        });
    }

    /** Fish Audio se configurado, com o Gemini de reserva quando falta chave ou o pedido falha. */
    private static CompletableFuture<Audio.Pcm> speak(ServerPlayer player, String text, String geminiVoice,
                                                      NegotiationBrain brain, boolean canned) {
        Supplier<CompletableFuture<Audio.Pcm>> gemini = () -> cached(canned,
                "gemini|" + Config.TTS_MODEL.get() + "|" + geminiVoice, text, () -> brain.speak(text, geminiVoice));
        if (!"fish".equals(Config.voiceProvider())) return gemini.get();
        String key = Config.fishApiKey();
        if (key.isEmpty()) {
            if (!warnedFishFallback) {
                warnedFishFallback = true;
                Barganhe.LOG.warn("Fish Audio selecionado sem chave; usando a voz do Gemini como reserva.");
            }
            return gemini.get();
        }
        String model = Config.FISH_MODEL.get(), voice = Config.FISH_VOICE.get(), language = Config.FISH_LANGUAGE.get();
        FishAudio fish = new FishAudio(key, model, voice, language, Config.FISH_LATENCY.get());
        return cached(canned, "fish|" + model + "|" + voice + "|" + language, text, () -> fish.speak(text, geminiVoice))
                .exceptionallyCompose(error -> {
                    Barganhe.LOG.warn("Falha no Fish Audio: {}", error.getMessage());
                    Throwable cause = cause(error);
                    String why = cause instanceof FishAudio.ApiException api
                            ? (api.status == 402 ? "sem créditos ou sem acesso ao modelo (erro 402)" : "erro " + api.status)
                            : "sem resposta";
                    player.server.execute(() -> warnVoice(player, "Fish Audio falhou: " + why
                            + ". Usando a voz do Gemini."));
                    return gemini.get();
                });
    }

    private static CompletableFuture<Audio.Pcm> cached(boolean canned, String voiceId, String text,
                                                       Supplier<CompletableFuture<Audio.Pcm>> generate) {
        if (!canned) return generate.get();
        if (voiceCache == null) voiceCache = new VoiceCache(FMLPaths.CONFIGDIR.get().resolve("barganhe/falas"));
        return voiceCache.get(voiceId, text, generate);
    }

    private static void warnVoice(ServerPlayer player, String message) {
        long now = System.currentTimeMillis();
        Long last = LAST_VOICE_WARNING.get(player.getUUID());
        if (last != null && now - last < VOICE_WARNING_COOLDOWN) return;
        LAST_VOICE_WARNING.put(player.getUUID(), now);
        tell(player, message);
    }

    private static Throwable cause(Throwable error) {
        return error instanceof CompletionException && error.getCause() != null ? error.getCause() : error;
    }

    private static void react(Villager villager, Mood mood) {
        if (mood == Mood.NEUTRO) return;
        if (mood == Mood.AMEACADO || mood == Mood.ASSALTO) {
            ((ServerLevel) villager.level()).sendParticles(ParticleTypes.SPLASH,
                    villager.getX(), villager.getY() + 2, villager.getZ(), 20, 0.3, 0.2, 0.3, 0);
            villager.playSound(SoundEvents.VILLAGER_HURT, 0.5f, villager.getVoicePitch());
            return;
        }
        boolean good = mood == Mood.CONVENCIDO || mood == Mood.AGRADADO;
        ((ServerLevel) villager.level()).sendParticles(good ? ParticleTypes.HAPPY_VILLAGER : ParticleTypes.ANGRY_VILLAGER,
                villager.getX(), villager.getY() + 2, villager.getZ(), 5, 0.3, 0.2, 0.3, 0);
        villager.playSound(good ? SoundEvents.VILLAGER_YES : SoundEvents.VILLAGER_NO, 0.5f, villager.getVoicePitch());
    }

    private static String explain(Throwable error) {
        Throwable cause = cause(error);
        if (cause instanceof GeminiBrain.ApiException api) {
            if (api.status == 429) return "Limite gratuito do Gemini atingido. Tente daqui a pouco.";
            if (api.status == 400 || api.status == 401 || api.status == 403) {
                return "O Gemini recusou o pedido. Confira a chave (detalhes no log do servidor).";
            }
            if (api.status == 404) return "Modelo do Gemini não encontrado. Confira o config.";
        }
        return "Não consegui falar com o Gemini (detalhes no log do servidor).";
    }

    /** Aplica o acordo quando a tela de trocas abre; o jogo desfaz sozinho ao fechar. */
    @SubscribeEvent
    public static void onTradeScreen(PlayerContainerEvent.Open event) {
        if (!(event.getContainer() instanceof MerchantMenu) || !(event.getEntity() instanceof ServerPlayer player)) return;
        for (Villager villager : player.level().getEntitiesOfClass(Villager.class,
                player.getBoundingBox().inflate(16), v -> v.getTradingPlayer() == player)) {
            int percent = Config.rules()
                    .current(HaggleStore.load(villager, player.getUUID()), HaggleStore.today(villager)).percent();
            if (percent == 0) continue;
            for (MerchantOffer offer : villager.getOffers()) {
                offer.addToSpecialPriceDiff(HaggleRules.priceDiff(offer.getBaseCostA().getCount(), percent));
            }
        }
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        BarganheVoicePlugin.flushFinished(event.getServer());
        GolemAlarm.tick(event.getServer());
        HonorHostility.tick(event.getServer());
        collectDebts(event.getServer());
        for (Map.Entry<UUID, Conversation> entry : ACTIVE.entrySet()) {
            ServerPlayer player = event.getServer().getPlayerList().getPlayer(entry.getKey());
            Conversation c = entry.getValue();
            if (player == null) {
                drop(entry.getKey());
            } else if (HonorHostility.isHostile(player)) {
                end(player, "O villager fugiu de você por causa da sua honra baixa.");
            } else if (!c.villager.isAlive() || c.villager.level() != player.level()
                    || c.villager.distanceTo(player) > MAX_DISTANCE
                    || !c.thinking && System.currentTimeMillis() - c.lastActivity > IDLE_MILLIS) {
                end(player, "Conversa encerrada.");
            } else if (!c.villager.isTrading()) {
                c.villager.getNavigation().stop();
                c.villager.getLookControl().setLookAt(player);
            }
        }
    }

    /** Quem passa perto de um villager com o fiado vencido é cobrado. */
    private static void collectDebts(MinecraftServer server) {
        if (++debtScan < 100 || !Config.HONOR_ENABLED.get()) return;
        debtScan = 0;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            for (Villager villager : player.level().getEntitiesOfClass(Villager.class,
                    player.getBoundingBox().inflate(16), v -> CreditStore.hasDebt(v, player.getUUID()))) {
                if (CreditService.penalizeIfOverdue(player, villager)) {
                    tell(player, "O " + name(villager) + " está cobrando o fiado atrasado.");
                }
            }
        }
    }

    /** /barganhe falar, honra e config. */
    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("barganhe")
                .then(Commands.literal("falar")
                        .then(Commands.argument("texto", StringArgumentType.greedyString()).executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            if (!isTalking(player.getUUID())) {
                                tell(player, "Primeiro use Shift + clique direito (mão vazia) em um villager.");
                                return 0;
                            }
                            submit(player, new NegotiationBrain.PlayerLine(null, StringArgumentType.getString(ctx, "texto")));
                            return 1;
                        })))
                .then(Commands.literal("honra")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            int honor = HonorStore.get(player);
                            String state = Config.HONOR_ENABLED.get() ? "" : " (sistema desativado)";
                            tell(player, "Honra: " + honor + "/" + Honor.MAX + " - " + Honor.tier(honor).label
                                    + ". Fiado a partir de " + Config.HONOR_CREDIT_MIN.get() + "." + state);
                            return 1;
                        })
                        .then(Commands.literal("definir")
                                .requires(source -> source.hasPermission(2))
                                .then(Commands.argument("valor", IntegerArgumentType.integer(Honor.MIN, Honor.MAX))
                                        .executes(ctx -> {
                                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                                            int old = HonorStore.get(player);
                                            int value = IntegerArgumentType.getInteger(ctx, "valor");
                                            HonorStore.set(player, value);
                                            if (value == old) {
                                                tell(player, "A honra já é " + value + ".");
                                            } else {
                                                HonorService.notifyPlayer(player, value - old, value,
                                                        "Honra definida por operador", old);
                                            }
                                            return 1;
                                        }))))
                .then(Commands.literal("config").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    if (player.connection != null
                            && NetworkRegistry.hasChannel(player.connection, OpenConfigPayload.TYPE.id())) {
                        PacketDistributor.sendToPlayer(player, OpenConfigPayload.INSTANCE);
                    } else {
                        tell(player, "Abra as configurações pelo menu de mods ou pela tecla de atalho (padrão: K).");
                    }
                    return 1;
                })));
    }

    /** Golems criados pelo mod não viram fonte de ferro. */
    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (event.getEntity().getPersistentData().getBoolean(GolemAlarm.SPAWNED_TAG)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        drop(event.getEntity().getUUID());
    }

    /** Bater no villager encerra a conversa/troca e interrompe o que estiver aberto. */
    public static void onVillagerAttacked(ServerPlayer player, Villager villager) {
        Conversation conversation = ACTIVE.get(player.getUUID());
        if (conversation != null && conversation.villager == villager) {
            end(player, villager.isAlive() ? "O villager fugiu depois de ser atacado!" : "A conversa terminou.");
        }
        if (villager.getTradingPlayer() == player) {
            villager.setTradingPlayer(null);
            player.closeContainer();
        }
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        ACTIVE.keySet().forEach(ConversationManager::drop);
        GolemAlarm.clear();
        HonorHostility.clear();
    }

    private static void drop(UUID player) {
        ACTIVE.remove(player);
        BarganheVoicePlugin.reset(player);
    }

    private static void end(ServerPlayer player, String message) {
        drop(player.getUUID());
        tell(player, message);
    }

    private static void tell(ServerPlayer player, String message) {
        player.sendSystemMessage(Component.literal("[Barganhe] " + message).withStyle(ChatFormatting.YELLOW));
    }

    private static String name(Villager villager) {
        return villager.getDisplayName().getString();
    }

    /** Região/dialeto do villager conforme o bioma onde ele está. */
    public static RegionalDialect.Region region(Villager villager) {
        String path = villager.level().getBiome(villager.blockPosition()).unwrapKey()
                .map(key -> key.location().getPath()).orElse("");
        return RegionalDialect.forBiome(path);
    }

    private static String profession(Villager villager) {
        VillagerProfession p = villager.getVillagerData().getProfession();
        return BuiltInRegistries.VILLAGER_PROFESSION.getKey(p).getPath() + ", nível " + villager.getVillagerData().getLevel();
    }

    private static List<String> trades(Villager villager) {
        List<String> out = new ArrayList<>();
        for (MerchantOffer offer : villager.getOffers()) {
            String cost = item(offer.getBaseCostA());
            if (!offer.getCostB().isEmpty()) cost += " e " + item(offer.getCostB());
            out.add((out.size() + 1) + ") cobra " + cost + " por " + item(offer.getResult()));
        }
        if (out.isEmpty()) out.add("nenhuma (você não tem trabalho)");
        return out;
    }

    private static String item(ItemStack stack) {
        return stack.getCount() + " " + BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
    }

    private ConversationManager() {}
}
