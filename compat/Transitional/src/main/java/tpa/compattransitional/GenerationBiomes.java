package tpa.compattransitional;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import tpa.compat.Biomes.Impl;

public final class GenerationBiomes implements Impl {
   public Holder<Biome> uncachedBiome(ServerLevel level, int x, int y, int z) {
      return level.getUncachedNoiseBiome(x, y, z);
   }
}
