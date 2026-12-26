package com.barganhe.sound;

import com.barganhe.Barganhe;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Sons próprios do mod (notificações de honra). */
public final class BarganheSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, Barganhe.ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> HIGH_HONOR = register("high_honor");
    public static final DeferredHolder<SoundEvent, SoundEvent> LOW_HONOR = register("low_honor");

    private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(
                ResourceLocation.fromNamespaceAndPath(Barganhe.ID, name)));
    }

    public static void register(IEventBus modBus) {
        SOUNDS.register(modBus);
    }

    private BarganheSounds() {}
}
