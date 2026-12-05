package tpa.compattransitional;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import tpa.compat.Teleports.Impl;

/** 1.21 - 1.21.11 teleport: the level argument moved to the end of teleportTo. */
public final class GenerationTeleports implements Impl {

    @Override
    public void to(ServerPlayer player, ServerLevel level, double x, double y, double z) {
        player.teleportTo(level, x, y, z, player.getYRot(), player.getXRot());
    }
}
