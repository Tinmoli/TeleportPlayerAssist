package tpa.compatlegacyera;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import tpa.compat.Teleports.Impl;

/** 1.20.1 teleport: seven-argument teleportTo with the level as first parameter. */
public final class GenerationTeleports implements Impl {

    @Override
    public void to(ServerPlayer player, ServerLevel level, double x, double y, double z) {
        player.teleportTo(level, x, y, z, player.getYRot(), player.getXRot());
    }
}
