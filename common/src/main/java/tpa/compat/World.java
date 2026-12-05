package tpa.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * World metrics that moved between generations.
 *
 * <ul>
 *   <li>1.20.1 - 1.21.1: {@code getMinBuildHeight()}, spawn position from {@code getSharedSpawnPos()}
 *   <li>1.21.2 - 26.3: {@code getMinY()}, spawn position from {@code getRespawnData().pos()}
 * </ul>
 */
public final class World {

    public interface Impl {

        int minY(ServerLevel level);

        int maxY(ServerLevel level);

        /** World spawn position used as the centre of a random teleport search. */
        BlockPos spawn(ServerLevel level);
    }

    private static Impl impl;

    public static void setImpl(Impl value) {
        impl = value;
    }

    private static Impl impl() {
        if (impl == null) {
            throw new IllegalStateException("World compat not registered");
        }
        return impl;
    }

    public static int minY(ServerLevel level) {
        return impl().minY(level);
    }

    public static int maxY(ServerLevel level) {
        return impl().maxY(level);
    }

    public static BlockPos spawn(ServerLevel level) {
        return impl().spawn(level);
    }
}
