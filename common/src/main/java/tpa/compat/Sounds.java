package tpa.compat;

import net.minecraft.sounds.SoundEvent;

/**
 * Sound events.
 *
 * <p>{@code SoundEvent#location()} is public in 26.x but private in 1.20.1 - 1.21.1, so the id is
 * taken from the registry instead of the event itself.
 */
public final class Sounds {

    public interface Impl {

        /** Rebuilds the event with an audible range instead of the fixed registry range. */
        SoundEvent variableRange(SoundEvent event);
    }

    private static Impl impl;

    public static void setImpl(Impl value) {
        impl = value;
    }

    public static SoundEvent variableRange(SoundEvent event) {
        if (impl == null) {
            throw new IllegalStateException("Sounds compat not registered");
        }
        return impl.variableRange(event);
    }
}
