package com.barganhe.conversation;

import com.barganhe.Config;
import com.barganhe.haggle.GolemAlarm;
import com.barganhe.routine.RoutinePlan;
import com.barganhe.routine.RoutinePlan.Job;
import com.barganhe.routine.Stalls;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Rotinas no horário de trabalho: lavoura, pesca, tosquia, barraca de vendas e o ofício de cada um.
 * A rotina do jogo continua valendo (dormir, sino, fugir); aqui só se diz aonde ir enquanto trabalham.
 */
public final class Routines {
    /** Marca o item posto na mão pela rotina, para nunca ficar para sempre com o villager. */
    private static final String HELD_TAG = "barganhe_rotina_item";
    private static final double RADIUS = 48;
    private static final float SPEED = 0.5f;
    /** Desiste de um destino que não alcança. */
    private static final int WALK_LIMIT = 30 * 20;

    private static final class State {
        final Villager villager;
        final Job planned;
        final long start = tick;
        Job job;
        BlockPos target, water;
        long since, next, biteAt;

        State(Villager villager, Job planned) {
            this.villager = villager;
            this.planned = planned;
            this.job = planned;
        }
    }

    private record Village(List<BlockPos> stalls, long at) {}

    private static final Map<UUID, State> STATES = new HashMap<>();
    private static final Map<GlobalPos, Village> VILLAGES = new HashMap<>();
    private static final Set<Villager> NEAR = new HashSet<>();
    private static long tick;

    static void tick(MinecraftServer server) {
        if (++tick % 5 != 0) return;
        if (!Config.ROUTINES.get()) {
            STATES.values().forEach(Routines::release);
            STATES.clear();
            return;
        }
        if (tick % 40 == 0) {
            NEAR.clear();
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                NEAR.addAll(player.serverLevel().getEntitiesOfClass(Villager.class,
                        player.getBoundingBox().inflate(RADIUS), Villager::isAlive));
            }
            // Quem ficou longe de todos larga o que segurava.
            STATES.values().removeIf(state -> {
                if (NEAR.contains(state.villager)) return false;
                release(state);
                return true;
            });
        }
        for (Villager villager : NEAR) {
            Job job = plan(villager);
            State state = STATES.get(villager.getUUID());
            if (job == Job.NADA) {
                if (state != null) {
                    release(state);
                    STATES.remove(villager.getUUID());
                }
                continue;
            }
            // Sem ter o que fazer na tarefa do turno, tenta de novo depois de um tempo no ofício.
            if (state == null || state.planned != job || state.job != job && tick - state.start > 400) {
                if (state != null) release(state);
                state = new State(villager, job);
                STATES.put(villager.getUUID(), state);
            }
            run((ServerLevel) villager.level(), state);
        }
    }

    private static Job plan(Villager villager) {
        if (!villager.isAlive() || villager.isBaby() || villager.isSleeping() || villager.hurtTime > 0
                || villager.getTradingPlayer() != null || !villager.getBrain().isActive(Activity.WORK)
                || ConversationManager.busy(villager) || GolemAlarm.isFleeing(villager)
                || RaidAlarm.underAttack(villager)) {
            return Job.NADA;
        }
        String profession = BuiltInRegistries.VILLAGER_PROFESSION
                .getKey(villager.getVillagerData().getProfession()).getPath();
        return RoutinePlan.of(profession, villager.level().getDayTime() % 24000, villager.getUUID().hashCode());
    }

    private static void run(ServerLevel level, State state) {
        Villager villager = state.villager;
        if (tick < state.next) {
            if (state.target != null) head(villager, state.target);
            return;
        }
        if (state.target == null) {
            state.target = pick(level, state);
            state.since = tick;
            if (state.target == null) {
                if (state.job != Job.OFICIO) {
                    state.job = Job.OFICIO;
                } else {
                    state.next = tick + 200;
                }
                return;
            }
            if (state.job != Job.BANCA) hold(villager, tool(villager));
        }
        head(villager, state.target);
        double reach = state.job == Job.PESCA || state.job == Job.BANCA ? 2 : 7;
        if (villager.position().distanceToSqr(Vec3.atBottomCenterOf(state.target)) > reach) {
            if (tick - state.since > WALK_LIMIT) {
                state.target = null;
                state.job = Job.OFICIO;
                state.next = tick + 200;
            }
            return;
        }
        state.since = tick;
        switch (state.job) {
            case LAVOURA -> {
                tendCrop(level, villager, state.target);
                state.target = null;
                state.next = tick + 40;
            }
            case PESCA -> fish(level, state);
            case TOSQUIA -> {
                shear(level, villager);
                state.target = null;
                state.next = tick + 200;
            }
            case BANCA -> sell(level, state);
            default -> work(level, state);
        }
    }

    private static BlockPos pick(ServerLevel level, State state) {
        Villager villager = state.villager;
        BlockPos home = villager.getBrain().getMemory(MemoryModuleType.JOB_SITE)
                .filter(site -> site.dimension() == level.dimension())
                .map(GlobalPos::pos).orElse(villager.blockPosition());
        return switch (state.job) {
            case LAVOURA -> level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)
                    ? BlockPos.findClosestMatch(home, 10, 3, pos -> needsWork(level, pos)).map(BlockPos::immutable).orElse(null) : null;
            case PESCA -> {
                state.water = BlockPos.findClosestMatch(home, 12, 4, pos -> shore(level, pos) != null).map(BlockPos::immutable).orElse(null);
                yield state.water == null ? null : shore(level, state.water);
            }
            case TOSQUIA -> level.getEntitiesOfClass(Sheep.class, new AABB(home).inflate(16), Sheep::readyForShearing)
                    .stream().findFirst().map(Sheep::blockPosition).orElse(null);
            case BANCA -> freeStall(level, villager);
            default -> home;
        };
    }

    // ---- lavoura

    /** Plantação madura ou terra arada vazia. */
    private static boolean needsWork(ServerLevel level, BlockPos pos) {
        if (!level.isLoaded(pos)) return false;
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof CropBlock crop) return crop.isMaxAge(state);
        return state.isAir() && level.getBlockState(pos.below()).getBlock() instanceof FarmBlock;
    }

    /** Colhe e replanta, ou planta a terra vazia com o que cresce ao lado. Público para o teste no jogo. */
    public static void tendCrop(ServerLevel level, Villager villager, BlockPos pos) {
        if (!needsWork(level, pos)) return;
        BlockState state = level.getBlockState(pos);
        villager.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        if (state.getBlock() instanceof CropBlock crop) {
            for (ItemStack drop : Block.getDrops(state, level, pos, null)) villager.getInventory().addItem(drop);
            level.setBlockAndUpdate(pos, crop.getStateForAge(0));
            level.playSound(null, pos, SoundEvents.CROP_BREAK, SoundSource.BLOCKS, 1, 1);
            return;
        }
        Block seed = Blocks.WHEAT;
        for (BlockPos side : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 0, 1))) {
            if (level.getBlockState(side).getBlock() instanceof CropBlock crop) {
                seed = crop;
                break;
            }
        }
        BlockState planted = seed.defaultBlockState();
        if (!planted.canSurvive(level, pos)) return;
        level.setBlockAndUpdate(pos, planted);
        level.playSound(null, pos, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 1, 1);
    }

    // ---- pesca

    /** Se pos é água com céu livre, o lugar seco ao lado onde dá para ficar; senão null. */
    private static BlockPos shore(ServerLevel level, BlockPos pos) {
        if (!level.isLoaded(pos) || !level.getFluidState(pos).is(FluidTags.WATER)
                || !level.getFluidState(pos).isSource() || !level.getBlockState(pos.above()).isAir()) {
            return null;
        }
        for (net.minecraft.core.Direction side : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            BlockPos stand = pos.relative(side).above();
            if (free(level, stand) && free(level, stand.above()) && !free(level, stand.below())
                    && level.getFluidState(stand).isEmpty()) {
                return stand;
            }
        }
        return null;
    }

    private static void fish(ServerLevel level, State state) {
        Villager villager = state.villager;
        BlockPos water = state.water;
        villager.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(water));
        double x = water.getX() + 0.5, y = water.getY() + 1, z = water.getZ() + 0.5;
        if (state.biteAt == 0) {
            hold(villager, new ItemStack(Items.FISHING_ROD));
            villager.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            villager.playSound(SoundEvents.FISHING_BOBBER_THROW, 0.6f, 1);
            level.sendParticles(ParticleTypes.SPLASH, x, y, z, 8, 0.1, 0, 0.1, 0);
            state.biteAt = tick + 100 + level.random.nextInt(140);
        } else if (tick >= state.biteAt) {
            villager.playSound(SoundEvents.FISHING_BOBBER_SPLASH, 0.6f, 1);
            level.sendParticles(ParticleTypes.FISHING, x, y, z, 20, 0.2, 0, 0.2, 0.1);
            Item catched = level.random.nextInt(4) == 0 ? Items.SALMON : Items.COD;
            hold(villager, new ItemStack(catched));
            state.biteAt = 0;
            state.next = tick + 60;
        } else if (tick % 20 == 0) {
            level.sendParticles(ParticleTypes.BUBBLE_POP, x, y, z, 2, 0.1, 0, 0.1, 0);
        }
    }

    // ---- tosquia

    private static void shear(ServerLevel level, Villager villager) {
        level.getEntitiesOfClass(Sheep.class, villager.getBoundingBox().inflate(3), Sheep::readyForShearing)
                .stream().findFirst().ifPresent(sheep -> {
                    sheep.setSheared(true);
                    villager.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                    villager.playSound(SoundEvents.SHEEP_SHEAR, 1, 1);
                });
    }

    // ---- barraca

    /** As barracas em volta do sino desta vila (relidas a cada minuto). */
    static List<BlockPos> stalls(ServerLevel level, GlobalPos bell) {
        Village village = VILLAGES.get(bell);
        if (village != null && tick - village.at() < 1200) return village.stalls();
        BlockPos c = bell.pos();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        Stalls.Grid grid = (x, y, z) -> {
            pos.set(x, y, z);
            if (!level.isLoaded(pos)) return Stalls.Cell.CHAO;
            BlockState state = level.getBlockState(pos);
            if (state.is(BlockTags.WOOL) || state.is(BlockTags.WOOL_CARPETS)) return Stalls.Cell.TETO;
            if (state.is(BlockTags.FENCES)) return Stalls.Cell.CERCA;
            return state.getCollisionShape(level, pos).isEmpty() && state.getFluidState().isEmpty()
                    ? Stalls.Cell.LIVRE : Stalls.Cell.CHAO;
        };
        List<BlockPos> found = Stalls.find(grid, c.getX() - 24, c.getX() + 24, c.getY() - 4, c.getY() + 8,
                        c.getZ() - 24, c.getZ() + 24)
                .stream().map(s -> new BlockPos(s.x(), s.y(), s.z())).toList();
        VILLAGES.put(bell, new Village(found, tick));
        return found;
    }

    private static BlockPos freeStall(ServerLevel level, Villager villager) {
        if (villager.getOffers().isEmpty()) return null;
        GlobalPos bell = villager.getBrain().getMemory(MemoryModuleType.MEETING_POINT)
                .filter(b -> b.dimension() == level.dimension()).orElse(null);
        if (bell == null) return null;
        return stalls(level, bell).stream()
                .filter(stall -> STATES.values().stream()
                        .noneMatch(s -> s.job == Job.BANCA && stall.equals(s.target)))
                .min(java.util.Comparator.comparingDouble(stall -> stall.distSqr(villager.blockPosition())))
                .orElse(null);
    }

    /** Atrás da barraca, mostrando uma mercadoria de cada vez. */
    private static void sell(ServerLevel level, State state) {
        Villager villager = state.villager;
        var offers = villager.getOffers();
        if (!offers.isEmpty()) {
            hold(villager, offers.get(level.random.nextInt(offers.size())).getResult().copy());
        }
        villager.getBrain().getMemory(MemoryModuleType.MEETING_POINT)
                .ifPresent(bell -> villager.getBrain().setMemory(MemoryModuleType.LOOK_TARGET,
                        new BlockPosTracker(bell.pos())));
        if (level.random.nextInt(4) == 0) villager.playSound(SoundEvents.VILLAGER_AMBIENT, 0.6f, villager.getVoicePitch());
        state.next = tick + 120 + level.random.nextInt(80);
    }

    // ---- ofício

    private static void work(ServerLevel level, State state) {
        Villager villager = state.villager;
        SoundEvent sound = villager.getVillagerData().getProfession().workSound();
        if (sound != null) villager.playSound(sound, 0.7f, villager.getVoicePitch());
        villager.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        BlockPos at = state.target;
        var particle = switch (BuiltInRegistries.VILLAGER_PROFESSION
                .getKey(villager.getVillagerData().getProfession()).getPath()) {
            case "armorer", "toolsmith", "weaponsmith", "mason" -> ParticleTypes.CRIT;
            case "cleric" -> ParticleTypes.WITCH;
            case "librarian", "cartographer" -> ParticleTypes.ENCHANT;
            default -> ParticleTypes.HAPPY_VILLAGER;
        };
        level.sendParticles(particle, at.getX() + 0.5, at.getY() + 1.2, at.getZ() + 0.5, 6, 0.2, 0.1, 0.2, 0);
        state.next = tick + 60 + level.random.nextInt(60);
    }

    private static ItemStack tool(Villager villager) {
        return new ItemStack(switch (BuiltInRegistries.VILLAGER_PROFESSION
                .getKey(villager.getVillagerData().getProfession()).getPath()) {
            case "armorer" -> Items.SHIELD;
            case "butcher" -> Items.BEEF;
            case "cartographer" -> Items.MAP;
            case "cleric" -> Items.GLASS_BOTTLE;
            case "farmer" -> Items.IRON_HOE;
            case "fisherman" -> Items.FISHING_ROD;
            case "fletcher" -> Items.ARROW;
            case "leatherworker" -> Items.LEATHER;
            case "librarian" -> Items.BOOK;
            case "mason" -> Items.BRICK;
            case "shepherd" -> Items.SHEARS;
            case "toolsmith" -> Items.IRON_PICKAXE;
            case "weaponsmith" -> Items.IRON_SWORD;
            default -> Items.AIR;
        });
    }

    // ----

    private static boolean free(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    private static void head(Villager villager, BlockPos to) {
        if (villager.position().distanceToSqr(Vec3.atBottomCenterOf(to)) > 2) {
            villager.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(to, SPEED, 0));
            villager.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(to.above()));
        } else {
            villager.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        }
    }

    private static void hold(Villager villager, ItemStack stack) {
        villager.setItemSlot(EquipmentSlot.MAINHAND, stack);
        villager.setDropChance(EquipmentSlot.MAINHAND, 0);
        villager.getPersistentData().putBoolean(HELD_TAG, true);
    }

    /** Também usado ao carregar o mundo, se o jogo fechou no meio de uma tarefa. */
    static void emptyHands(Villager villager) {
        if (!villager.getPersistentData().getBoolean(HELD_TAG)) return;
        villager.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        villager.getPersistentData().remove(HELD_TAG);
    }

    private static void release(State state) {
        emptyHands(state.villager);
        state.villager.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
    }

    static void clear() {
        STATES.values().forEach(Routines::release);
        STATES.clear();
        NEAR.clear();
        VILLAGES.clear();
    }

    private Routines() {}
}
