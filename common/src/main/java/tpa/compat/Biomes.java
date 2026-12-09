package tpa.compat;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;

/**
 * Biome sampling that reads the noise router without loading a chunk.
 *
 * <ul>
 *   <li>up to the 26.3 line: {@code getUncachedNoiseBiome}
 *   <li>the 26.4 line renamed it to {@code getUncachedBiome}
 * </ul>
 */
public final class Biomes {

    public interface Impl {

        /** Biome at the given quart coordinates, sampled without touching a chunk. */
        Holder<Biome> uncachedBiome(ServerLevel level, int x, int y, int z);
    }

    private static Impl impl;

    public static void setImpl(Impl value) {
        impl = value;
    }

    private static Impl impl() {
        if (impl == null) {
            throw new IllegalStateException("Biomes compat not registered");
        }
        return impl;
    }

    public static Holder<Biome> uncachedBiome(ServerLevel level, int x, int y, int z) {
        return impl().uncachedBiome(level, x, y, z);
    }
}
