package tpa.compatcontemporary;

import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import tpa.compat.Teleports.Impl;

public final class GenerationTeleports implements Impl {
   public void to(ServerPlayer player, ServerLevel level, double x, double y, double z) {
      player.teleportTo(level, x, y, z, Set.of(), player.getYRot(), player.getXRot(), false);
   }
}
