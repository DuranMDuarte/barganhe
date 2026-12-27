package com.barganhe.conversation;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;

/** Texto flutuando sobre o villager, para quando não há chat nem voz. */
public final class SpeechBubbles {
    static final String TAG = "barganhe_balao";

    private record Bubble(Display.TextDisplay display, Villager villager, long until, boolean thinking) {}

    private static final Map<UUID, Bubble> ACTIVE = new ConcurrentHashMap<>();

    /** Três pontos enquanto o villager pensa no que dizer; some quando a fala sai. */
    static void thinking(Villager villager) {
        put(villager, "...", 90 * 20, true); // o limite é só uma garantia
    }

    static void hideThinking(Villager villager) {
        Bubble bubble = ACTIVE.get(villager.getUUID());
        if (bubble != null && bubble.thinking) remove(villager.getUUID());
    }

    static void show(Villager villager, String text) {
        put(villager, text, Math.min(200, 60 + text.length()), false);
    }

    private static void put(Villager villager, String text, long ticks, boolean thinking) {
        if (!(villager.level() instanceof ServerLevel level)) return;
        remove(villager.getUUID());
        Display.TextDisplay display = EntityType.TEXT_DISPLAY.create(level);
        if (display == null) return;
        CompoundTag tag = new CompoundTag();
        tag.putString("text", Component.Serializer.toJson(Component.literal(text), level.registryAccess()));
        tag.putString("billboard", "center");
        tag.putInt("line_width", 160);
        display.load(tag);
        display.addTag(TAG);
        place(display, villager);
        level.addFreshEntity(display);
        ACTIVE.put(villager.getUUID(), new Bubble(display, villager, level.getGameTime() + ticks, thinking));
    }

    static void tick() {
        ACTIVE.forEach((id, bubble) -> {
            if (!bubble.villager.isAlive() || bubble.display.isRemoved()
                    || bubble.villager.level().getGameTime() > bubble.until) {
                remove(id);
            } else {
                place(bubble.display, bubble.villager);
            }
        });
    }

    static boolean isActive(Display.TextDisplay display) {
        return ACTIVE.values().stream().anyMatch(b -> b.display == display);
    }

    static boolean has(Villager villager) {
        return ACTIVE.containsKey(villager.getUUID());
    }

    static void clear() {
        ACTIVE.keySet().forEach(SpeechBubbles::remove);
    }

    private static void place(Display.TextDisplay display, Villager villager) {
        display.setPos(villager.getX(), villager.getY() + villager.getBbHeight() + 0.55, villager.getZ());
    }

    private static void remove(UUID villager) {
        Bubble bubble = ACTIVE.remove(villager);
        if (bubble != null) bubble.display.discard();
    }

    private SpeechBubbles() {}
}
