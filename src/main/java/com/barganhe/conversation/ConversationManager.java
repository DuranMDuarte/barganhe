package com.barganhe.conversation;

import com.barganhe.Barganhe;
import com.barganhe.Config;
import com.barganhe.ai.FishAudio;
import com.barganhe.ai.AiLevel;
import com.barganhe.ai.GeminiBrain;
import com.barganhe.ai.NegotiationBrain;
import com.barganhe.haggle.Request;
import com.barganhe.speech.Lines;
import com.barganhe.speech.Recorded;
import com.barganhe.speech.Subtitles;
import com.barganhe.speech.VoiceCache;
import com.barganhe.speech.Topic;
import com.barganhe.offline.OfflineBrain;
import com.barganhe.offline.VoiceModel;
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
import com.barganhe.region.Disguise;
import com.barganhe.haggle.OtherCoins;
import com.barganhe.haggle.Charm;
import com.barganhe.network.OpenConfigPayload;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.raid.Raider;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.trading.MerchantOffer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.TradeWithVillagerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

public final class ConversationManager {
    private static final double MAX_DISTANCE = 7;
    private static final long IDLE_MILLIS = 90_000;
    /** Silêncio do jogador, depois do "oi", até o villager puxar assunto. */
    private static final long PROMPT_MILLIS = 6_000;
    private static final int SUBTITLE_WIDTH = 60;

    /** Legenda em andamento na barra de ação de um jogador. */
    private static final class Caption {
        final String speaker;
        final List<String> chunks;
        final long start = System.currentTimeMillis(), duration;
        String shown = "";
        int ticks;

        Caption(String speaker, String speech, long duration) {
            this.speaker = speaker;
            this.chunks = Subtitles.chunks(speech, SUBTITLE_WIDTH);
            this.duration = duration;
        }
    }

    private static final Map<UUID, Caption> CAPTIONS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> STATUS_AT = new ConcurrentHashMap<>();
    private static final Map<UUID, String> STATUS = new ConcurrentHashMap<>();

    /** AVULSA: fala fora de uma conversa (troca feita, agressão). */
    private enum Kind { SAUDACAO, ASSUNTO, RESPOSTA, AVULSA }

    /** Tela de trocas aberta por um jogador. */
    private static final class Trading {
        final Villager villager;
        int percent;
        boolean thanked;

        Trading(Villager villager) {
            this.villager = villager;
        }
    }

    private record Leaving(Villager villager, Vec3 to, long until) {}

    private static final Map<UUID, Leaving> LEAVING = new ConcurrentHashMap<>();
    private static final Map<UUID, Trading> TRADING = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_HURT_LINE = new ConcurrentHashMap<>();
    /** Dias do jogo em que o villager guarda raiva de quem o agrediu ou assaltou. */
    private static final int GRUDGE_DAYS = 3;
    private static final Map<UUID, Conversation> ACTIVE = new ConcurrentHashMap<>();
    private static volatile boolean warnedFishFallback;
    private static final long VOICE_WARNING_COOLDOWN = 5 * 60_000L;
    private static final Map<UUID, Long> LAST_VOICE_WARNING = new ConcurrentHashMap<>();
    private static VoiceCache voiceCache;
    private static int debtScan;
    /** Para o /barganhe diagnostico: até onde a última fala de cada jogador chegou. */
    private static final Map<UUID, String> LAST_HEARD = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_AUDIO = new ConcurrentHashMap<>();

    public static String lastHeard(UUID player) {
        return LAST_HEARD.get(player);
    }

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
        start(player, villager);
    }

    private static void start(ServerPlayer player, Villager villager) {
        if (villager.isBaby() || villager.isSleeping() || GolemAlarm.isFleeing(villager)) {
            tell(player, "Este villager não pode conversar agora.");
            return;
        }
        if (!Config.offline() && Config.apiKey().isEmpty()) {
            tell(player, "Falta a chave do Gemini. Coloque a chave ou mude o modo para offline no menu (tecla K).");
            return;
        }
        if (RaidAlarm.underAttack(villager)) {
            RaidAlarm.shout(villager, Lines.Situation.INVASAO_CALMA);
            tell(player, "O villager está em pânico com a invasão.");
            return;
        }
        BarganheVoicePlugin.reset(player.getUUID());
        ACTIVE.put(player.getUUID(), new Conversation(villager));
        status(player, "Conversa iniciada");
        tell(player, "Conversando com o " + name(villager) + ". Fale no microfone do chat de voz. "
                + "Shift + clique direito de novo para encerrar.");
        boolean fishVoice = "fish".equals(Config.voiceProvider()) && !Config.fishApiKey().isEmpty();
        if (Config.offline()) {
            tell(player, "Modo offline: o que você fala é entendido no computador do servidor.");
            prepareVoiceModel(player);
            if (Config.CLEAN_CHAT.get() && VoiceModel.state() != VoiceModel.State.PRONTO) {
                SpeechBubbles.show(villager, "(preparando o reconhecimento de voz...)");
            }
        } else {
            tell(player, "O que você falar durante a conversa é enviado ao Google (Gemini)"
                    + (fishVoice ? " e a resposta em voz ao Fish Audio." : "."));
        }
        preferRecordedLines();
        greet(player, ACTIVE.get(player.getUUID()));
    }

    private static void prepareVoiceModel(ServerPlayer player) {
        if (VoiceModel.state() == VoiceModel.State.PRONTO) return;
        tell(player, "Preparando o reconhecimento de voz (na primeira vez baixa cerca de 31 MB)...");
        MinecraftServer server = player.server;
        VoiceModel.prepare(voiceModelFolder(), Config.MODEL_DOWNLOAD.get()).thenAccept(ok -> server.execute(() ->
                tell(player, ok ? "Reconhecimento de voz pronto. Pode falar."
                        : "Não consegui preparar o reconhecimento de voz (veja o log). Use /barganhe falar <texto>.")));
    }

    private static java.nio.file.Path voiceModelFolder() {
        return FMLPaths.CONFIGDIR.get().resolve("barganhe/vosk");
    }

    /** Só um "oi" curto, para não atropelar quem já chega falando. */
    /** No modo offline sem chave de voz (ou sem permissão de gerar) só dá para ouvir o que está gravado. */
    private static void preferRecordedLines() {
        boolean onlyRecorded = Config.offline() && defaultVoice()
                && (Config.fishApiKey().isEmpty() || !Config.OFFLINE_MAKE_VOICE.get());
        Lines.onlyVoiced(onlyRecorded ? Recorder::has : text -> true);
    }

    private static void greet(ServerPlayer player, Conversation conversation) {
        Villager villager = conversation.villager;
        CreditService.penalizeIfOverdue(player, villager);
        boolean cold = !Lines.isJobless(professionId(villager)) && region(villager, player).hostileToOutsiders
                || Config.HONOR_ENABLED.get() && Honor.isLow(HonorStore.get(player));
        Lines.Situation hello = rude(player, villager) ? Lines.Situation.OI_BRAVO
                : cold ? Lines.Situation.OI_SECO : Lines.Situation.OI;
        String speech = Lines.pick(hello, region(villager, player), new java.util.Random());
        if (hello == Lines.Situation.OI_BRAVO) conversation.sinceSwear = 0;
        conversation.promptAt = System.currentTimeMillis() + 2_000 + PROMPT_MILLIS;
        if (Config.aiLevel() == AiLevel.TOTAL) {
            String mood = hello == Lines.Situation.OI_BRAVO ? " Você está com raiva dele."
                    : hello == Lines.Situation.OI_SECO ? " Seja seco e desconfiado." : "";
            open(player, conversation, "O jogador chegou para conversar. Cumprimente com no máximo quatro palavras."
                    + mood, speech, Kind.SAUDACAO);
            return;
        }
        conversation.remember("Villager: " + speech);
        say(player, conversation, speech, true, brain(), Kind.SAUDACAO);
    }

    /** O jogador ficou calado depois do "oi": o villager puxa assunto, uma vez. */
    private static void bringUpTopic(ServerPlayer player, Conversation conversation) {
        Villager villager = conversation.villager;
        RegionalDialect.Region region = region(villager, player);
        boolean lowHonor = Config.HONOR_ENABLED.get() && Honor.isLow(HonorStore.get(player));
        String speech;
        if (Lines.isJobless(professionId(villager))) {
            speech = line(villager, lowHonor ? Lines.Situation.SEM_OFICIO_DESCONFIADO : Lines.Situation.SEM_OFICIO_ASSUNTO);
        } else if (CreditService.isOverdue(player, villager)) {
            speech = line(villager, Lines.Situation.COBRANCA);
        } else if (lowHonor) {
            speech = line(villager, Lines.Situation.SAUDACAO_BAIXA_HONRA);
        } else if (region.hostileToOutsiders) {
            speech = line(villager, Lines.Situation.SAUDACAO_FORASTEIRO);
        } else {
            java.util.Random random = new java.util.Random();
            int roll = random.nextInt(100);
            speech = roll < 60 ? line(villager, Lines.Situation.OFERTA, region)
                    : roll < 80 ? Lines.greeting(professionId(villager), region, random)
                    : line(villager, Lines.Situation.ASSUNTO, region);
        }
        if (rude(player, villager) && conversation.maySwear(player.getRandom().nextInt(100))) {
            speech = Insults.curse(speech);
        }
        if (Config.aiLevel() != AiLevel.ECONOMICA) {
            conversation.lastActivity = System.currentTimeMillis();
            open(player, conversation, CreditService.isOverdue(player, villager)
                    ? "O jogador ficou calado. Cobre o fiado atrasado que ele tem com você."
                    : "O jogador ficou calado depois do cumprimento. Puxe um assunto.", speech, Kind.ASSUNTO);
            return;
        }
        conversation.remember("Villager: " + speech);
        conversation.lastActivity = System.currentTimeMillis();
        say(player, conversation, speech, true, brain(), Kind.ASSUNTO);
    }

    /** Fala captada pelo microfone (já no thread do servidor). */
    public static void onVoice(ServerPlayer player, byte[] wav) {
        LAST_AUDIO.put(player.getUUID(), System.currentTimeMillis());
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
        conversation.turn++;
        preferRecordedLines();
        SpeechBubbles.thinking(conversation.villager);
        if (!Config.offline()) hum(conversation);
        conversation.lastActivity = System.currentTimeMillis();

        Villager villager = conversation.villager;
        // A arma e os sorteios são decididos agora, para a fala combinar com o que o jogo fará.
        Weapon weapon = Weapons.classify(player.getMainHandItem());
        int robberyRoll = player.getRandom().nextInt(100);
        boolean canGive = Config.ROBBERY.get() && !Lines.isJobless(professionId(villager))
                && Robbery.hasLoot(villager);
        HaggleRules rules = Config.rules();
        HaggleRules.Deal deal = rules.current(HaggleStore.load(villager, player.getUUID()), HaggleStore.today(villager));
        boolean offline = Config.offline();
        NegotiationBrain brain = offline ? new OfflineBrain() : brain();
        int honor = Config.HONOR_ENABLED.get() ? HonorStore.get(player) : 0;
        RegionalDialect.Region region = region(villager, player);
        boolean creditEligible = Config.HONOR_ENABLED.get() && !region.hostileToOutsiders
                && Honor.canGetCredit(honor, Config.HONOR_CREDIT_MIN.get());
        boolean lowHonor = Config.HONOR_ENABLED.get() && (Honor.isLow(honor) || HonorHostility.isHostile(player));
        NegotiationBrain.VillagerContext context = new NegotiationBrain.VillagerContext(
                profession(villager), Personality.trait(villager.getUUID()), trades(villager), deal.percent(),
                rules.roundsPerDay() - deal.roundsUsed(), List.copyOf(conversation.history), Config.LANGUAGE.get(),
                Robbery.robbedToday(villager), Intimidation.script(weapon, robberyRoll, canGive), honor, creditEligible,
                lowHonor || hasGrudge(player, villager), region, Config.CANNED_LINES.get(), Config.aiLevel(), null);

        MinecraftServer server = player.server;
        CompletableFuture<NegotiationBrain.Reply> answering = brain.reply(context, line);
        // No modo auto, se a IA falhar (limite ou sem internet) o modo offline assume.
        if (!offline && "auto".equalsIgnoreCase(Config.MODE.get().trim())) {
            answering = answering.exceptionallyCompose(error -> {
                Barganhe.LOG.warn("Gemini falhou, respondendo offline: {}", cause(error).getMessage());
                if (line.text() == null && VoiceModel.state() != VoiceModel.State.PRONTO) {
                    VoiceModel.prepare(voiceModelFolder(), Config.MODEL_DOWNLOAD.get());
                    return CompletableFuture.failedFuture(cause(error));
                }
                server.execute(() -> warnVoice(player, "A IA falhou; respondendo no modo offline."));
                return new OfflineBrain().reply(context, line);
            });
        }
        answering.whenComplete((reply, error) -> server.execute(() -> {
            conversation.thinking = false;
            // A conversa pode ter acabado enquanto a IA respondia.
            if (ACTIVE.get(player.getUUID()) != conversation || !villager.isAlive()) return;
            SpeechBubbles.hideThinking(villager);
            if (error != null) {
                conversation.playerSpoke = true;
                Barganhe.LOG.warn("Falha ao responder: {}", error.getMessage());
                String why = offline ? "Não entendi sua voz agora; o reconhecimento ainda não está pronto."
                        : explain(error);
                tell(player, why);
                // Mesmo com erro o villager diz alguma coisa.
                say(player, conversation, line(villager, Lines.isJobless(professionId(villager))
                        ? Lines.Situation.SEM_OFICIO_NAO_ENTENDI : Lines.Situation.NAO_ENTENDI), true, brain,
                        Kind.RESPOSTA);
                return;
            }
            conversation.lastActivity = System.currentTimeMillis();
            answer(player, conversation, context, line, reply, brain, weapon, robberyRoll, canGive);
        }));
    }

    /** "Hmmm" enquanto a IA pensa. Gravado com a voz padrão; com outra voz, o murmúrio do próprio jogo. */
    private static void hum(Conversation conversation) {
        Villager villager = conversation.villager;
        if (!Config.VOICE_REPLY.get() || "nenhum".equals(Config.voiceProvider())) return;
        Audio.Pcm pcm = null;
        if (defaultVoice() && Config.aiLevel() != AiLevel.TOTAL) {
            pcm = Recorded.load(line(villager, Lines.Situation.PENSANDO, null), Recorder.folder());
            if (pcm == null) pcm = Recorded.load("Hum.", Recorder.folder());
        }
        long duration = pcm == null ? 0 : BarganheVoicePlugin.play(villager, pcm);
        if (duration == 0) villager.playSound(SoundEvents.VILLAGER_AMBIENT, 0.6f, villager.getVoicePitch());
        conversation.humUntil = System.currentTimeMillis() + duration;
    }

    private static boolean defaultVoice() {
        return "fish".equals(Config.voiceProvider())
                && Config.FISH_VOICE.get().trim().equals(Config.FISH_VOICE.getDefault());
    }

    private static void answer(ServerPlayer player, Conversation conversation,
                               NegotiationBrain.VillagerContext context, NegotiationBrain.PlayerLine line,
                               NegotiationBrain.Reply reply, NegotiationBrain brain,
                               Weapon weapon, int robberyRoll, boolean canGive) {
        Villager villager = conversation.villager;
        String heard = line.text() != null ? line.text() : reply.heard();
        // Só ruído: não gasta rodada. Se o "hmmm" já tocou, o villager pede para repetir (uma vez só).
        if (heard.isBlank()) {
            if (conversation.humUntil > 0 && !conversation.missed) {
                conversation.missed = true;
                say(player, conversation, line(villager, Lines.isJobless(professionId(villager))
                        ? Lines.Situation.SEM_OFICIO_NAO_ENTENDI : Lines.Situation.NAO_ENTENDI), true, brain,
                        Kind.RESPOSTA);
            }
            return;
        }
        conversation.missed = false;
        conversation.playerSpoke = true;
        LAST_HEARD.put(player.getUUID(), heard);
        Barganhe.LOG.debug("Fala entendida: {} ({}, {})", heard, reply.mood(), reply.request());
        boolean jobless = Lines.isJobless(professionId(villager));
        int honor = Config.HONOR_ENABLED.get() ? HonorStore.get(player) : 0;
        boolean angry = rude(player, villager);

        // Amigo, patrão... e o sotaque fingido mexem na reação antes de calcular o preço.
        Lines.Situation disguise = null;
        boolean hostileMood = reply.mood() == Mood.AMEACADO || reply.mood() == Mood.ASSALTO
                || reply.mood() == Mood.OFENDIDO;
        if (!jobless && !hostileMood) {
            Mood mood = reply.mood();
            if (reply.request() == Request.NENHUM) {
                mood = Charm.apply(mood, heard, reply.topic() == Topic.PEDIDO_DESCONTO, player.getRandom().nextInt(100));
            }
            if (region(villager).hostileToOutsiders && !angry && reply.request() == Request.NENHUM) {
                Disguise.Event event = hearAccent(player, villager, heard);
                if (event == Disguise.Event.ENGANOU) {
                    disguise = Lines.Situation.DISFARCE_OK;
                    mood = Mood.AGRADADO;
                } else if (event == Disguise.Event.DESMASCARADO) {
                    disguise = Lines.Situation.DISFARCE_CAIU;
                    mood = Mood.OFENDIDO;
                }
            }
            reply = new NegotiationBrain.Reply(reply.heard(), reply.speech(), mood, reply.request(), reply.item(),
                    reply.topic());
        }
        // Desculpa, cantada e perguntas pessoais não mexem no preço.
        boolean chatting = reply.topic().isChat() && reply.request() == Request.NENHUM && disguise == null
                && (reply.mood() == Mood.AGRADADO || reply.mood() == Mood.CONVENCIDO || reply.mood() == Mood.NEUTRO);
        if (chatting) {
            reply = new NegotiationBrain.Reply(reply.heard(), reply.speech(), Mood.NEUTRO, reply.request(),
                    reply.item(), reply.topic());
        }
        RegionalDialect.Region region = region(villager, player);
        boolean lowHonor = Config.HONOR_ENABLED.get() && (Honor.isLow(honor) || HonorHostility.isHostile(player));
        boolean intimidation = reply.mood() == Mood.AMEACADO || reply.mood() == Mood.ASSALTO;
        // Sob ameaça não se conversa sobre fiado nem despedida.
        Request request = intimidation || jobless && reply.request() != Request.TCHAU
                ? Request.NENHUM : reply.request();

        HaggleRules rules = Config.rules();
        long today = HaggleStore.today(villager);
        HaggleRules.Deal before = rules.current(HaggleStore.load(villager, player.getUUID()), today);
        Intimidation outcome = Intimidation.of(reply.mood(), weapon, robberyRoll, canGive);
        boolean overdue = CreditService.isOverdue(player, villager);
        boolean wantsDiscount = reply.mood() == Mood.CONVENCIDO || reply.mood() == Mood.AGRADADO;
        // Pedidos (fiado, pagar, tchau) não mexem no preço nem gastam rodada.
        // Conversa neutra e desempregados não gastam rodada de barganha.
        boolean unchanged = jobless || reply.mood() == Mood.NEUTRO || request != Request.NENHUM
                || intimidation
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
        boolean upset = angry || lowHonor || hasGrudge(player, villager);
        if (chatting && (reply.speech().isBlank() || reply.topic() == Topic.PORQUE_BRAVO && Config.CANNED_LINES.get())) {
            situation = Lines.chat(reply.topic(), upset);
            // Fala nova ainda sem gravação: melhor um "e o que mais?" ouvido do que uma resposta muda.
            if (!Lines.hasVoice(situation)) situation = Lines.Situation.NEUTRO;
        } else if (jobless) {
            if (reply.speech().isBlank() || Config.CANNED_LINES.get() && intimidation) {
                situation = joblessSituation(reply);
            }
        } else if (disguise != null) situation = disguise;
        else if (credit != null) situation = credit.situation();
        else if (request == Request.NAO_QUER) situation = Lines.Situation.RECUSOU;
        else if (request == Request.QUER) situation = Lines.Situation.ACEITOU;
        else if (request == Request.TCHAU) situation = Lines.Situation.DESPEDIDA;
        else if (overdue && wantsDiscount) situation = Lines.Situation.COBRANCA;
        else if (Config.CANNED_LINES.get() && intimidation) situation = situationFor(reply, outcome, before, after, rules);
        else if (reply.speech().isBlank()) situation = situationFor(reply, outcome, before, after, rules);

        if (!Config.CLEAN_CHAT.get()) {
            player.sendSystemMessage(Component.literal("Você: " + heard).withStyle(ChatFormatting.GRAY));
        }
        // Nos modos com mais IA, a fala pronta vira só reserva.
        AiLevel level = context.level();
        String event = null;
        if (level != AiLevel.ECONOMICA) {
            boolean haggled = !jobless && !chatting && !intimidation && request == Request.NENHUM;
            boolean closed = haggled && reply.mood() != Mood.NEUTRO && before.roundsUsed() >= rules.roundsPerDay();
            boolean atLimit = haggled && wantsDiscount && after.percent() >= before.percent();
            boolean goodbye = request == Request.TCHAU || request == Request.NAO_QUER;
            event = decided(disguise, credit, overdue && wantsDiscount, closed, atLimit);
            if (level == AiLevel.MAIS && goodbye) {
                if (jobless) situation = Lines.Situation.SEM_OFICIO_DESPEDIDA;
            } else if (event != null) {
                if (situation == null) situation = closed ? Lines.Situation.FECHADO : Lines.Situation.NO_LIMITE;
            } else if (!reply.speech().isBlank()) {
                situation = null;
            }
        }

        // Assalto e insulto sempre têm troco; só a honra baixa xinga de vez em quando.
        boolean alwaysCurse = Config.SWEARING.get()
                && (reply.mood() == Mood.ASSALTO || angry && reply.mood() == Mood.OFENDIDO);
        boolean offended = reply.mood() == Mood.OFENDIDO;
        boolean mayCurse = (angry || lowHonor) && !chatting;
        Lines.Situation fallback = situation;
        java.util.function.BiConsumer<String, Boolean> deliver = (text, canned) -> {
            String speech = text;
            // A IA já xinga sozinha nos modos com mais IA.
            if (canned || level == AiLevel.ECONOMICA) {
                if (alwaysCurse) {
                    speech = Insults.curse(speech);
                    conversation.sinceSwear = 0;
                } else if (offended) {
                    speech = Insults.ensure(speech, region);
                } else if (mayCurse && conversation.maySwear(player.getRandom().nextInt(100))) {
                    speech = angry ? Insults.curse(speech) : Insults.ensure(speech, region);
                }
            }
            conversation.remember("Villager: " + speech);
            say(player, conversation, speech, canned, brain, Kind.RESPOSTA);
        };
        conversation.remember("Jogador: " + heard);
        if (event != null) {
            conversation.thinking = true;
            SpeechBubbles.thinking(villager);
            improvise(player.server, brain, context.about(event)).thenAccept(text -> player.server.execute(() -> {
                conversation.thinking = false;
                if (!villager.isAlive()) return;
                deliver.accept(text.isBlank() ? line(villager, fallback) : text, text.isBlank());
            }));
        } else if (fallback != null) {
            deliver.accept(line(villager, fallback), true);
        } else {
            deliver.accept(reply.speech(), false);
        }
        if (credit != null) tell(player, credit.message());
        if (after.percent() != before.percent()) {
            String total = after.percent() == 0 ? "preço normal"
                    : after.percent() < 0 ? -after.percent() + "% de desconto" : after.percent() + "% mais caro";
            tell(player, (after.percent() < before.percent() ? "O preço melhorou: " : "O preço piorou: ") + total);
        }
        refreshPrices(player, villager);
        if (request == Request.NENHUM) react(villager, reply.mood());
        if (outcome == Intimidation.PEITA && !jobless) tell(player, "Ele não se intimidou.");
        if (outcome == Intimidation.ENTREGA_E_FOGE && Robbery.handOver(villager, player) > 0) {
            tell(player, "O villager entregou tudo!");
        }
        if (reply.mood() == Mood.ASSALTO) holdGrudge(player, villager);
        if (Config.HONOR_ENABLED.get()) {
            if (reply.mood() == Mood.AMEACADO) {
                HonorService.change(player, -Config.HONOR_THREAT_LOSS.get(), "Você ameaçou um villager");
            } else if (reply.mood() == Mood.ASSALTO) {
                HonorService.change(player, -Config.HONOR_ROBBERY_LOSS.get(), "Você assaltou um villager");
            }
        }
        if (outcome == Intimidation.FOGE || outcome == Intimidation.ENTREGA_E_FOGE) {
            // Corre até um golem; sem golem possível, só foge para longe.
            boolean golem = GolemAlarm.start(villager, player) != null;
            if (!golem) HonorHostility.fleeFromAttack(villager, player);
            if (TRADING.containsKey(player.getUUID())) player.closeContainer();
            end(player, golem ? "O villager fugiu para chamar um golem de ferro!" : "O villager fugiu!");
        } else if (request == Request.NAO_QUER) {
            if (TRADING.containsKey(player.getUUID())) player.closeContainer();
            walkAway(villager, player);
            end(player, "O villager foi embora.");
        } else if (request == Request.TCHAU) {
            end(player, "Conversa encerrada.");
        }
    }

    /** O que o jogo decidiu e a fala da IA, escrita antes, não tinha como saber; null = nada a corrigir. */
    private static String decided(Lines.Situation disguise, CreditService.Result credit, boolean overdue,
                                  boolean closed, boolean atLimit) {
        if (disguise == Lines.Situation.DISFARCE_OK) {
            return "O sotaque fingido do jogador te convenceu: trate-o como conterrâneo e conceda um preço melhor.";
        }
        if (disguise == Lines.Situation.DISFARCE_CAIU) {
            return "Você percebeu que o sotaque do jogador é falso: fique ofendido, o preço subiu.";
        }
        if (credit != null) {
            return "O jogador pediu fiado ou quis pagar o que deve. Resultado decidido pelo jogo ("
                    + (credit.ok() ? "aceito" : "não concluído") + "): " + credit.message().getString();
        }
        if (overdue) return "O jogador pediu desconto, mas tem fiado atrasado com você: cobre e não dê desconto.";
        if (closed) return "O jogador insiste, mas o preço está fechado por hoje.";
        if (atLimit) return "O jogador pediu desconto, mas o preço não pode baixar mais: recuse sem prometer nada.";
        return null;
    }

    /** Uma fala escrita pela IA para um acontecimento; texto vazio se a IA falhar. */
    private static CompletableFuture<String> improvise(MinecraftServer server, NegotiationBrain brain,
                                                       NegotiationBrain.VillagerContext context) {
        return brain.reply(context, new NegotiationBrain.PlayerLine(null, "(acontecimento do jogo)"))
                .thenApply(NegotiationBrain.Reply::speech)
                .exceptionally(error -> {
                    Barganhe.LOG.warn("Gemini falhou ao criar uma fala: {}", cause(error).getMessage());
                    return "";
                });
    }

    /** Fala sobre um villager fora de uma conversa (venda, agressão, invasão). */
    static CompletableFuture<String> improvise(Villager villager, String event) {
        NegotiationBrain.VillagerContext context = new NegotiationBrain.VillagerContext(
                profession(villager), Personality.trait(villager.getUUID()), trades(villager), 0,
                Config.rules().roundsPerDay(), List.of(), Config.LANGUAGE.get(), false, "", 0, false, false,
                region(villager), false, AiLevel.TOTAL, event);
        return improvise(villager.getServer(), brain(), context);
    }

    /** O mesmo, mas com o que o villager sabe deste jogador e desta conversa. */
    private static NegotiationBrain.VillagerContext talking(ServerPlayer player, Conversation conversation) {
        Villager villager = conversation.villager;
        int honor = Config.HONOR_ENABLED.get() ? HonorStore.get(player) : 0;
        boolean lowHonor = Config.HONOR_ENABLED.get() && (Honor.isLow(honor) || HonorHostility.isHostile(player));
        return new NegotiationBrain.VillagerContext(profession(villager), Personality.trait(villager.getUUID()),
                trades(villager), dealPercent(player, villager), Config.rules().roundsPerDay(),
                List.copyOf(conversation.history), Config.LANGUAGE.get(), Robbery.robbedToday(villager), "", honor,
                false, lowHonor || hasGrudge(player, villager), region(villager, player), false, Config.aiLevel(), null);
    }

    /** "Oi" ou assunto escrito pela IA; descartado se o jogador falar antes. */
    private static void open(ServerPlayer player, Conversation conversation, String event, String fallback, Kind kind) {
        int turn = conversation.turn;
        improvise(player.server, brain(), talking(player, conversation).about(event))
                .thenAccept(text -> player.server.execute(() -> {
                    if (ACTIVE.get(player.getUUID()) != conversation || turn != conversation.turn
                            || conversation.playerSpoke || conversation.thinking) return;
                    String speech = text.isBlank() ? fallback : text;
                    conversation.remember("Villager: " + speech);
                    conversation.lastActivity = System.currentTimeMillis();
                    say(player, conversation, speech, text.isBlank(), brain(), kind);
                }));
    }

    @SubscribeEvent
    public static void onRaiderDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Raider raider) RaidAlarm.onRaiderKilled(raider);
    }

    /** Sem negócio, o villager se afasta do jogador andando. */
    private static void walkAway(Villager villager, ServerPlayer player) {
        Vec3 away = LandRandomPos.getPosAway(villager, 10, 7, player.position());
        if (away != null) LEAVING.put(villager.getUUID(), new Leaving(villager, away, villager.level().getGameTime() + 100));
    }

    /** O destino é repetido por alguns segundos, senão a rotina do villager o troca. */
    private static void tickLeaving() {
        LEAVING.values().removeIf(leaving -> {
            Villager villager = leaving.villager();
            if (!villager.isAlive() || villager.level().getGameTime() > leaving.until()) return true;
            villager.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(leaving.to(), 0.5f, 1));
            return false;
        });
    }

    /** Em conversa, nas trocas ou indo embora: a rotina de trabalho espera. */
    static boolean busy(Villager villager) {
        return LEAVING.containsKey(villager.getUUID())
                || ACTIVE.values().stream().anyMatch(c -> c.villager == villager)
                || TRADING.values().stream().anyMatch(t -> t.villager == villager);
    }

    private static Lines.Situation joblessSituation(NegotiationBrain.Reply reply) {
        if (reply.mood() == Mood.AMEACADO) return Lines.Situation.SEM_OFICIO_AMEACA;
        if (reply.mood() == Mood.ASSALTO) return Lines.Situation.SEM_OFICIO_ASSALTO;
        if (reply.mood() == Mood.OFENDIDO) return Lines.Situation.SEM_OFICIO_OFENDIDO;
        if (reply.mood() == Mood.IRRITADO) return Lines.Situation.SEM_OFICIO_IRRITADO;
        if (reply.request() == Request.TCHAU) return Lines.Situation.SEM_OFICIO_DESPEDIDA;
        if (reply.request() != Request.NENHUM) return Lines.Situation.SEM_OFICIO_PEDIDO;
        return switch (reply.topic()) {
            case COMO_VAI -> Lines.Situation.SEM_OFICIO_COMO_VAI;
            case QUEM_E -> Lines.Situation.SEM_OFICIO_QUEM;
            case ELOGIO -> Lines.Situation.SEM_OFICIO_ELOGIO;
            case AGRADECIMENTO -> Lines.Situation.SEM_OFICIO_OBRIGADO;
            case ESTOQUE, PRECO, PEDIDO_DESCONTO, COMPRA_GRANDE, RECLAMACAO -> Lines.Situation.SEM_OFICIO_PEDIDO;
            case CUMPRIMENTO -> Lines.Situation.SEM_OFICIO_SAUDACAO;
            case NAO_ENTENDI -> Lines.Situation.SEM_OFICIO_NAO_ENTENDI;
            case REPETIDO -> Lines.Situation.SEM_OFICIO_REPETIDO;
            default -> Lines.Situation.SEM_OFICIO_PAPO;
        };
    }

    private static Lines.Situation situationFor(NegotiationBrain.Reply reply, Intimidation outcome,
                                                HaggleRules.Deal before, HaggleRules.Deal after, HaggleRules rules) {
        Mood mood = reply.mood();
        if (mood == Mood.AMEACADO) {
            return Lines.Situation.AMEACA_RECUSA;
        }
        if (mood == Mood.ASSALTO) {
            return outcome == Intimidation.ENTREGA_E_FOGE ? Lines.Situation.ASSALTO_ENTREGA : Lines.Situation.ASSALTO;
        }
        Topic topic = reply.topic();
        if (mood == Mood.NEUTRO) {
            return switch (topic) {
                case CUMPRIMENTO -> java.util.concurrent.ThreadLocalRandom.current().nextBoolean()
                        ? Lines.Situation.OFERTA : Lines.Situation.CUMPRIMENTO;
                case COMO_VAI -> Lines.Situation.COMO_VAI;
                case QUEM_E -> Lines.Situation.QUEM_E;
                case ESTOQUE -> Lines.Situation.ESTOQUE;
                case PRECO -> Lines.Situation.PRECO;
                case AGRADECIMENTO -> Lines.Situation.AGRADECIMENTO;
                case RECLAMACAO -> Lines.Situation.RECLAMACAO;
                case REPETIDO -> Lines.Situation.REPETIDO;
                case NAO_ENTENDI -> Lines.Situation.NAO_ENTENDI;
                default -> Lines.Situation.NEUTRO;
            };
        }
        if (before.roundsUsed() >= rules.roundsPerDay()) return Lines.Situation.FECHADO;
        if (mood == Mood.IRRITADO) return Lines.Situation.IRRITADO;
        if (mood == Mood.OFENDIDO) return Lines.Situation.OFENDIDO;
        // Só promete desconto se o preço realmente caiu.
        if (after.percent() >= before.percent()) return Lines.Situation.NO_LIMITE;
        return switch (topic) {
            case ELOGIO -> Lines.Situation.ELOGIO;
            case COMPRA_GRANDE -> Lines.Situation.COMPRA_GRANDE;
            case HISTORIA -> Lines.Situation.HISTORIA;
            default -> mood == Mood.CONVENCIDO ? Lines.Situation.CONVENCIDO : Lines.Situation.AGRADADO;
        };
    }

    private static String line(Villager villager, Lines.Situation situation, RegionalDialect.Region region) {
        return Lines.pick(situation, region, new java.util.Random());
    }

    private static String line(Villager villager, Lines.Situation situation) {
        return Lines.pick(situation, region(villager), new java.util.Random());
    }

    private static NegotiationBrain brain() {
        return new GeminiBrain(Config.apiKey(), Config.CHAT_MODEL.get(), Config.TTS_MODEL.get());
    }

    /** Voz, legenda na barra de ação e a fala no chat, tudo ao mesmo tempo. */
    private static void say(ServerPlayer player, Conversation conversation, String speech, boolean canned,
                            NegotiationBrain brain, Kind kind) {
        Villager villager = conversation.villager;
        int turn = ++conversation.turn;
        if (!Config.VOICE_REPLY.get() || "nenhum".equals(Config.voiceProvider())) {
            chatLine(player, villager, speech, canned);
            if (Config.CLEAN_CHAT.get()) SpeechBubbles.show(villager, speech);
            return;
        }
        if (kind == Kind.RESPOSTA) {
            conversation.deafUntil = System.currentTimeMillis() + 4_000; // enquanto a voz fica pronta
            SpeechBubbles.thinking(villager);
        }
        // A resposta espera o "hmmm" terminar, para as duas vozes não se atropelarem.
        long wait = kind == Kind.RESPOSTA ? Math.max(0, conversation.humUntil - System.currentTimeMillis()) : 0;
        speak(player, speech, Personality.voice(villager.getUUID()), brain, canned)
                .whenCompleteAsync((pcm, error) -> {
            if (error != null) Barganhe.LOG.warn("Falha na voz do villager: {}", error.getMessage());
            player.server.execute(() -> {
                // O "oi" e o assunto são descartados se o jogador começou a falar antes de ficarem prontos.
                if ((kind == Kind.SAUDACAO || kind == Kind.ASSUNTO) && (ACTIVE.get(player.getUUID()) != conversation
                        || turn != conversation.turn || conversation.playerSpoke
                        || BarganheVoicePlugin.isSpeaking(player.getUUID()))) {
                    return;
                }
                if (!conversation.thinking) SpeechBubbles.hideThinking(villager);
                if (error != null) warnVoice(player, "Não consegui gerar a voz; sigo só com legenda.");
                long duration = pcm == null ? 0 : BarganheVoicePlugin.play(villager, pcm);
                chatLine(player, villager, speech, canned);
                if (duration > 0 && Config.SUBTITLES.get()) caption(player, villager, speech, duration);
                if (duration == 0 && Config.CLEAN_CHAT.get()) SpeechBubbles.show(villager, speech);
                if (pcm == null && villager.isAlive()) {
                    villager.playSound(SoundEvents.VILLAGER_AMBIENT, 0.6f, villager.getVoicePitch());
                }
                // No "oi" o microfone segue aberto, para quem já chega falando.
                if (kind == Kind.SAUDACAO) {
                    conversation.promptAt = System.currentTimeMillis() + duration + PROMPT_MILLIS;
                } else {
                    conversation.deafUntil = System.currentTimeMillis() + (duration == 0 ? 0 : duration + 600);
                }
            });
        }, CompletableFuture.delayedExecutor(wait, java.util.concurrent.TimeUnit.MILLISECONDS));
    }

    /** A fala escrita no chat, com a origem (IA ou pré-pronta) se a opção estiver ligada. */
    private static void chatLine(ServerPlayer player, Villager villager, String speech, boolean canned) {
        boolean origin = Config.SHOW_ORIGIN.get();
        if (Config.CLEAN_CHAT.get() && !origin) return;
        MutableComponent text = Component.literal("<" + name(villager) + "> ")
                .withStyle(ChatFormatting.GREEN);
        if (origin) {
            text.append(Component.literal(canned ? "[Pré-pronta] " : "[IA] ").withStyle(ChatFormatting.AQUA));
        }
        text.append(Component.literal(speech).withStyle(ChatFormatting.WHITE));
        for (ServerPlayer nearby : ((ServerLevel) villager.level()).players()) {
            if (nearby == player || !Config.CLEAN_CHAT.get() && nearby.distanceTo(villager) <= 16) {
                nearby.sendSystemMessage(text);
            }
        }
    }

    private static void caption(ServerPlayer player, Villager villager, String speech, long duration) {
        for (ServerPlayer nearby : ((ServerLevel) villager.level()).players()) {
            if (nearby == player || nearby.distanceTo(villager) <= 16) {
                CAPTIONS.put(nearby.getUUID(), new Caption(name(villager), speech, duration));
            }
        }
    }

    /** A barra de ação apaga sozinha, então a legenda é reenviada até a voz acabar. */
    private static void tickCaptions(MinecraftServer server) {
        CAPTIONS.forEach((id, caption) -> {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            long elapsed = System.currentTimeMillis() - caption.start;
            if (player == null || elapsed > caption.duration + 300) {
                CAPTIONS.remove(id, caption);
                if (player != null) player.displayClientMessage(Component.empty(), true);
                return;
            }
            String chunk = Subtitles.at(caption.chunks, elapsed, caption.duration);
            if (chunk.equals(caption.shown) && ++caption.ticks < 20) return;
            caption.shown = chunk;
            caption.ticks = 0;
            MutableComponent line = Component.empty();
            // Com o chat limpo, o aviso de início ou fim da conversa não some atrás da legenda.
            Long at = STATUS_AT.get(id);
            if (at != null && System.currentTimeMillis() - at < 2_000) {
                line.append(Component.literal(STATUS.get(id) + " | ").withStyle(ChatFormatting.GRAY));
            }
            line.append(Component.literal(caption.speaker + ": ").withStyle(ChatFormatting.GREEN))
                    .append(Component.literal(chunk).withStyle(ChatFormatting.WHITE));
            player.displayClientMessage(line, true);
        });
    }

    /** Fish Audio se configurado, com o Gemini de reserva quando falta chave ou o pedido falha. */
    private static CompletableFuture<Audio.Pcm> speak(ServerPlayer player, String text, String geminiVoice,
                                                      NegotiationBrain brain, boolean canned) {
        // Fala gravada (na pasta de gravações ou no .jar): de graça e na hora, com a voz padrão de villager.
        if (canned && (Config.offline() || "fish".equals(Config.voiceProvider())
                && Config.FISH_VOICE.get().trim().equals(Config.FISH_VOICE.getDefault()))) {
            Audio.Pcm recorded = Recorded.load(text, Recorder.folder());
            if (recorded != null) return CompletableFuture.completedFuture(recorded);
        }
        // Offline sem permissão para gerar: só toca o que já está guardado.
        boolean mayGenerate = !Config.offline() || Config.OFFLINE_MAKE_VOICE.get();
        Supplier<CompletableFuture<Audio.Pcm>> gemini = () -> cached(canned,
                "gemini|" + Config.TTS_MODEL.get() + "|" + geminiVoice, text,
                () -> mayGenerate && !Config.apiKey().isEmpty() ? brain.speak(text, geminiVoice)
                        : CompletableFuture.completedFuture(null));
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
        return cached(canned, "fish|" + model + "|" + voice + "|" + language, text,
                () -> mayGenerate ? fish.speak(text, geminiVoice) : CompletableFuture.completedFuture(null))
                .exceptionallyCompose(error -> {
                    Barganhe.LOG.warn("Falha no Fish Audio: {}", error.getMessage());
                    Throwable cause = cause(error);
                    String why = cause instanceof FishAudio.ApiException api
                            ? (api.status == 402 ? "sem créditos ou sem acesso ao modelo (erro 402)" : "erro " + api.status)
                            : "sem resposta";
                    player.server.execute(() -> warnVoice(player, "Fish Audio falhou: " + why
                            + "."));
                    return gemini.get();
                });
    }

    /** Voz para uma fala de IA sem conversa (gritos de invasão). */
    static CompletableFuture<Audio.Pcm> voiceOf(ServerPlayer player, Villager villager, String speech) {
        return speak(player, speech, Personality.voice(villager.getUUID()), brain(), false);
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
        if (mood == Mood.AMEACADO) { // peita: fica bravo em vez de se assustar
            ((ServerLevel) villager.level()).sendParticles(ParticleTypes.ANGRY_VILLAGER,
                    villager.getX(), villager.getY() + 2, villager.getZ(), 8, 0.3, 0.2, 0.3, 0);
            villager.playSound(SoundEvents.VILLAGER_NO, 0.8f, villager.getVoicePitch());
            return;
        }
        if (mood == Mood.ASSALTO) {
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

    /** Ao abrir as trocas: moedas extras, acordo aplicado e conversa iniciada. */
    @SubscribeEvent
    public static void onTradeScreen(PlayerContainerEvent.Open event) {
        if (!(event.getContainer() instanceof MerchantMenu) || !(event.getEntity() instanceof ServerPlayer player)) return;
        for (Villager villager : player.level().getEntitiesOfClass(Villager.class,
                player.getBoundingBox().inflate(16), v -> v.getTradingPlayer() == player)) {
            Trading trading = new Trading(villager);
            if (Config.OTHER_COINS.get()) OtherCoins.add(villager);
            trading.percent = dealPercent(player, villager);
            for (MerchantOffer offer : villager.getOffers()) {
                offer.addToSpecialPriceDiff(HaggleRules.priceDiff(offer.getBaseCostA().getCount(), trading.percent));
            }
            TRADING.put(player.getUUID(), trading);
            Conversation current = ACTIVE.get(player.getUUID());
            if (Config.TALK_ON_TRADE.get() && (current == null || current.villager != villager)
                    && !HonorHostility.isHostile(player) && (Config.offline() || !Config.apiKey().isEmpty())) {
                if (current != null) drop(player.getUUID());
                start(player, villager);
            }
        }
    }

    @SubscribeEvent
    public static void onTradeClose(PlayerContainerEvent.Close event) {
        if (!(event.getContainer() instanceof MerchantMenu) || !(event.getEntity() instanceof ServerPlayer player)) return;
        Trading trading = TRADING.remove(player.getUUID());
        if (trading == null) return;
        // A conversa continua depois de fechar as trocas.
        OtherCoins.remove(trading.villager);
    }

    /** Troca feita: uma frase pronta e a conversa se fecha. */
    @SubscribeEvent
    public static void onTraded(TradeWithVillagerEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || !(event.getAbstractVillager() instanceof Villager villager)) return;
        OtherCoins.shareStock(villager, event.getMerchantOffer());
        Trading trading = TRADING.get(player.getUUID());
        if (trading == null || trading.thanked) return; // várias trocas seguidas: uma frase só
        trading.thanked = true;
        Conversation conversation = ACTIVE.get(player.getUUID());
        if (conversation != null && conversation.villager == villager) {
            end(player, "Negócio fechado. Conversa encerrada.");
        }
        boolean angry = rude(player, villager);
        aside(player, villager, angry ? Lines.Situation.VENDA_BRAVO : Lines.Situation.VENDA,
                "Você acabou de fechar uma venda com o jogador. Agradeça e se despeça."
                        + (angry ? " Você está com raiva dele." : ""));
    }

    /** Fala solta, fora da conversa: pronta, ou escrita na hora no modo 100% IA. */
    private static void aside(ServerPlayer player, Villager villager, Lines.Situation situation, String event) {
        String fallback = line(villager, situation);
        if (Config.aiLevel() != AiLevel.TOTAL) {
            say(player, new Conversation(villager), fallback, true, brain(), Kind.AVULSA);
            return;
        }
        improvise(villager, event).thenAccept(text -> player.server.execute(() -> {
            if (villager.isAlive()) {
                say(player, new Conversation(villager), text.isBlank() ? fallback : text, text.isBlank(), brain(),
                        Kind.AVULSA);
            }
        }));
    }

    private static int dealPercent(ServerPlayer player, Villager villager) {
        return Config.rules()
                .current(HaggleStore.load(villager, player.getUUID()), HaggleStore.today(villager)).percent();
    }

    /** O preço muda na tela de trocas aberta, sem precisar fechar. */
    private static void refreshPrices(ServerPlayer player, Villager villager) {
        Trading trading = TRADING.get(player.getUUID());
        if (trading == null || trading.villager != villager
                || !(player.containerMenu instanceof MerchantMenu menu)) return;
        int percent = dealPercent(player, villager);
        for (MerchantOffer offer : villager.getOffers()) {
            int base = offer.getBaseCostA().getCount();
            offer.addToSpecialPriceDiff(HaggleRules.priceDiff(base, percent) - HaggleRules.priceDiff(base, trading.percent));
        }
        trading.percent = percent;
        menu.slotsChanged(player.getInventory());
        player.sendMerchantOffers(menu.containerId, villager.getOffers(), villager.getVillagerData().getLevel(),
                villager.getVillagerXp(), villager.showProgressBar(), villager.canRestock());
    }

    private static String grudgeKey(ServerPlayer player) {
        return "barganhe_rancor_" + player.getUUID();
    }

    private static void holdGrudge(ServerPlayer player, Villager villager) {
        villager.getPersistentData().putLong(grudgeKey(player), HaggleStore.today(villager));
    }

    private static boolean hasGrudge(ServerPlayer player, Villager villager) {
        return villager.getPersistentData().contains(grudgeKey(player))
                && HaggleStore.today(villager) - villager.getPersistentData().getLong(grudgeKey(player)) < GRUDGE_DAYS;
    }

    /** O villager xinga este jogador? */
    private static boolean rude(ServerPlayer player, Villager villager) {
        return Config.SWEARING.get() && (hasGrudge(player, villager)
                || Config.HONOR_ENABLED.get() && Honor.isLow(HonorStore.get(player)));
    }

    private static Disguise.Event hearAccent(ServerPlayer player, Villager villager, String heard) {
        Disguise.Result result = Disguise.hear(disguiseState(player, villager), heard);
        var data = villager.getPersistentData();
        data.putString("barganhe_sotaque_" + player.getUUID(),
                HaggleStore.today(villager) + ";" + result.state().write());
        return result.event();
    }

    private static Disguise.State disguiseState(ServerPlayer player, Villager villager) {
        String stored = villager.getPersistentData().getString("barganhe_sotaque_" + player.getUUID());
        String today = HaggleStore.today(villager) + ";";
        return stored.startsWith(today) ? Disguise.State.read(stored.substring(today.length())) : Disguise.State.NONE;
    }

    /** A região como o villager a vive com este jogador (enganado = sem hostilidade). */
    public static RegionalDialect.Region region(Villager villager, ServerPlayer player) {
        RegionalDialect.Region region = region(villager);
        return region == RegionalDialect.Region.TAIGA && disguiseState(player, villager).fooled()
                ? RegionalDialect.Region.GAUCHO : region;
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        BarganheVoicePlugin.flushFinished(event.getServer());
        RaidAlarm.tick(event.getServer());
        tickLeaving();
        Routines.tick(event.getServer());
        GolemAlarm.tick(event.getServer());
        HonorHostility.tick(event.getServer());
        collectDebts(event.getServer());
        SpeechBubbles.tick();
        tickCaptions(event.getServer());
        for (Map.Entry<UUID, Conversation> entry : ACTIVE.entrySet()) {
            ServerPlayer player = event.getServer().getPlayerList().getPlayer(entry.getKey());
            Conversation c = entry.getValue();
            if (player == null) {
                drop(entry.getKey());
            } else if (RaidAlarm.underAttack(c.villager)) {
                end(player, "Invasão! O villager está em pânico.");
            } else if (HonorHostility.isHostile(player)) {
                end(player, "O villager fugiu de você por causa da sua honra baixa.");
            } else if (!c.villager.isAlive() || c.villager.level() != player.level()
                    || c.villager.distanceTo(player) > MAX_DISTANCE
                    || !c.thinking && System.currentTimeMillis() - c.lastActivity > IDLE_MILLIS) {
                end(player, "Conversa encerrada.");
            } else {
                if (!c.villager.isTrading()) {
                    c.villager.getNavigation().stop();
                    c.villager.getLookControl().setLookAt(player);
                }
                long now = System.currentTimeMillis();
                if (c.promptAt != 0 && now > c.promptAt) {
                    if (c.playerSpoke || c.villager.isTrading()) {
                        c.promptAt = 0;
                    } else if (c.thinking || BarganheVoicePlugin.isSpeaking(entry.getKey())) {
                        c.promptAt = now + 3_000; // pode ter sido só um ruído; espera mais um pouco
                    } else {
                        c.promptAt = 0;
                        bringUpTopic(player, c);
                    }
                }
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
                                reply(player, "Primeiro use Shift + clique direito (mão vazia) em um villager.");
                                return 0;
                            }
                            submit(player, new NegotiationBrain.PlayerLine(null, StringArgumentType.getString(ctx, "texto")));
                            return 1;
                        })))
                .then(Commands.literal("gravar")
                        .requires(source -> source.hasPermission(2) || source.getPlayer() != null
                                && source.getServer().isSingleplayerOwner(source.getPlayer().getGameProfile()))
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            reply(player, Recorder.summary());
                            reply(player, "Para começar, digite /barganhe gravar confirmar");
                            return 1;
                        })
                        .then(Commands.literal("confirmar").executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            Recorder.record(player.server, message -> reply(player, message));
                            return 1;
                        })))
                .then(Commands.literal("regravar")
                        .requires(source -> source.hasPermission(2) || source.getPlayer() != null
                                && source.getServer().isSingleplayerOwner(source.getPlayer().getGameProfile()))
                        .then(Commands.literal("confirmar")
                                .then(Commands.argument("trecho", StringArgumentType.greedyString()).executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    Recorder.redo(player.server, StringArgumentType.getString(ctx, "trecho"),
                                            message -> reply(player, message));
                                    return 1;
                                })))
                        .then(Commands.argument("trecho", StringArgumentType.greedyString()).executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            Recorder.preview(StringArgumentType.getString(ctx, "trecho"))
                                    .forEach(message -> reply(player, message));
                            return 1;
                        })))
                .then(Commands.literal("diagnostico").executes(ctx -> {
                    diagnose(ctx.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(Commands.literal("honra")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            int honor = HonorStore.get(player);
                            String state = Config.HONOR_ENABLED.get() ? "" : " (sistema desativado)";
                            reply(player, "Honra: " + honor + "/" + Honor.MAX + " - " + Honor.tier(honor).label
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
                                                reply(player, "A honra já é " + value + ".");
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
                        reply(player, "Abra as configurações pelo menu de mods ou pela tecla de atalho (padrão: K).");
                    }
                    return 1;
                })));
    }

    private static void diagnose(ServerPlayer player) {
        boolean offline = Config.offline();
        reply(player, "Versão " + net.neoforged.fml.ModList.get().getModContainerById(Barganhe.ID)
                .map(mod -> mod.getModInfo().getVersion().toString()).orElse("?")
                + " | modo " + Config.MODE.get() + " (agora: " + (offline ? "offline"
                : "IA " + Config.aiLevel().name().toLowerCase(java.util.Locale.ROOT)) + ")");
        reply(player, "Reconhecimento offline: " + VoiceModel.state().name().toLowerCase(java.util.Locale.ROOT));
        Long audio = LAST_AUDIO.get(player.getUUID());
        reply(player, audio == null ? "Microfone: nenhuma frase chegou ainda (converse com um villager e fale)."
                : "Microfone: última frase há " + (System.currentTimeMillis() - audio) / 1000 + " s.");
        reply(player, "Última fala entendida: " + LAST_HEARD.getOrDefault(player.getUUID(), "nenhuma"));
        reply(player, "Voz: " + Config.voiceProvider() + " | chave Fish: " + (Config.fishApiKey().isEmpty() ? "não" : "sim")
                + " | chave Gemini: " + (Config.apiKey().isEmpty() ? "não" : "sim"));
        var bell = player.serverLevel().getEntitiesOfClass(Villager.class, player.getBoundingBox().inflate(48))
                .stream().flatMap(v -> v.getBrain().getMemory(MemoryModuleType.MEETING_POINT).stream())
                .filter(b -> b.dimension() == player.level().dimension()).findFirst();
        reply(player, "Rotinas: " + (Config.ROUTINES.get() ? "ligadas" : "desligadas") + " | "
                + bell.map(b -> "barracas perto do sino: " + Routines.stalls(player.serverLevel(), b).size())
                        .orElse("nenhum villager com sino por perto"));
        if (offline) prepareVoiceModel(player);
    }

    /** Balão salvo junto do mundo (o jogo fechou no meio de uma fala) não volta. */
    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && event.getEntity().getTags().contains(SpeechBubbles.TAG)) {
            event.setCanceled(true);
        } else if (event.loadedFromDisk() && event.getEntity() instanceof Villager villager) {
            Routines.emptyHands(villager);
        }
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
        if (villager.isAlive()) {
            holdGrudge(player, villager);
            long now = System.currentTimeMillis();
            if (Config.SWEARING.get() && now - LAST_HURT_LINE.getOrDefault(villager.getUUID(), 0L) > 4_000) {
                LAST_HURT_LINE.put(villager.getUUID(), now);
                aside(player, villager, Lines.Situation.XINGA_AGRESSAO,
                        "O jogador acabou de bater em você. Reaja com raiva, xingando de leve.");
            }
        }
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
        SpeechBubbles.clear();
        RaidAlarm.clear();
        Routines.clear();
        LEAVING.clear();
        CAPTIONS.clear();
        TRADING.clear();
    }

    private static void drop(UUID player) {
        Conversation conversation = ACTIVE.remove(player);
        if (conversation != null && conversation.thinking) SpeechBubbles.hideThinking(conversation.villager);
        BarganheVoicePlugin.reset(player);
    }

    private static void end(ServerPlayer player, String message) {
        drop(player.getUUID());
        status(player, "Conversa finalizada");
        tell(player, message);
    }

    /** Os três avisos que sempre aparecem na barra de ação quando o chat limpo está ligado. */
    private static void status(ServerPlayer player, String message) {
        if (!Config.CLEAN_CHAT.get()) return;
        STATUS.put(player.getUUID(), message);
        STATUS_AT.put(player.getUUID(), System.currentTimeMillis());
        player.displayClientMessage(Component.literal(message), true);
    }

    /** Resposta a um comando que o próprio jogador digitou. */
    private static void reply(ServerPlayer player, String message) {
        player.sendSystemMessage(Component.literal("[Barganhe] " + message).withStyle(ChatFormatting.YELLOW));
    }

    private static void tell(ServerPlayer player, Component message) {
        if (Config.CLEAN_CHAT.get()) return;
        player.sendSystemMessage(Component.literal("[Barganhe] ").append(message).withStyle(ChatFormatting.YELLOW));
    }

    private static void tell(ServerPlayer player, String message) {
        if (Config.CLEAN_CHAT.get()) return;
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

    private static String professionId(Villager villager) {
        return BuiltInRegistries.VILLAGER_PROFESSION.getKey(villager.getVillagerData().getProfession()).getPath();
    }

    private static String profession(Villager villager) {
        VillagerProfession p = villager.getVillagerData().getProfession();
        return BuiltInRegistries.VILLAGER_PROFESSION.getKey(p).getPath() + ", nível " + villager.getVillagerData().getLevel();
    }

    private static List<String> trades(Villager villager) {
        List<String> out = new ArrayList<>();
        for (MerchantOffer offer : villager.getOffers()) {
            if (OtherCoins.isAlternative(villager.getOffers(), offer)) continue;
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
