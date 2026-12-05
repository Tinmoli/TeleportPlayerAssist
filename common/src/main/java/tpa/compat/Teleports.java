package tpa.compat;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Player teleport.
 *
 * <p>Every generation exposes {@code teleportTo(ServerLevel, x, y, z, yaw, pitch)}; the set of
 * relative-movement flags and the trailing boolean differ, so the call is wrapped once.
 */
public final class Teleports {

    public interface Impl {

        /** Moves the player to these absolute coordinates, keeping yaw and pitch. */
        void to(ServerPlayer player, ServerLevel level, double x, double y, double z);
    }

    private static Impl impl;

    public static void setImpl(Impl value) {
        impl = value;
    }

    public static void to(ServerPlayer player, ServerLevel level, double x, double y, double z) {
        if (impl == null) {
            throw new IllegalStateException("Teleports compat not registered");
        }
        impl.to(player, level, x, y, z);
    }
}
