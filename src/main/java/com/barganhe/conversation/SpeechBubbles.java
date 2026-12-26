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

    private record Bubble(Display.TextDisplay display, Villager villager, long until) {}

    private static final Map<UUID, Bubble> ACTIVE = new ConcurrentHashMap<>();

    static void show(Villager villager, String text) {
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
        long ticks = Math.min(200, 60 + text.length());
        ACTIVE.put(villager.getUUID(), new Bubble(display, villager, level.getGameTime() + ticks));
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
