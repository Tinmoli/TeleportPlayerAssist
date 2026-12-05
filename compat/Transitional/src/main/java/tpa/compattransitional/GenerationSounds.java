package tpa.compattransitional;

import net.minecraft.sounds.SoundEvent;

import tpa.compat.Sounds.Impl;

/** 1.21 - 1.21.11 sounds: the registry range is fixed, so the event is returned unchanged. */
public final class GenerationSounds implements Impl {

    @Override
    public SoundEvent variableRange(SoundEvent event) {
        return event;
    }
}
