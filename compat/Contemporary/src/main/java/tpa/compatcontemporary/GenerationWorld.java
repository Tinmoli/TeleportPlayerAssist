package tpa.compatcontemporary;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import tpa.compat.World.Impl;

public final class GenerationWorld implements Impl {
   public int minY(ServerLevel level) {
      return level.getMinY();
   }

   public int maxY(ServerLevel level) {
      return level.getMaxY();
   }

   public BlockPos spawn(ServerLevel level) {
      return level.getRespawnData().pos();
   }
}
