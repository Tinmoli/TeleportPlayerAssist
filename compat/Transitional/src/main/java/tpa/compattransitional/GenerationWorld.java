package tpa.compattransitional;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import tpa.compat.World.Impl;

/** 1.21 - 1.21.11 world bounds and spawn access. */
public final class GenerationWorld implements Impl {

    @Override
    public int minY(ServerLevel level) {
        return level.getMinBuildHeight();
    }

    @Override
    public int maxY(ServerLevel level) {
        return level.getMaxBuildHeight();
    }

    @Override
    public BlockPos spawn(ServerLevel level) {
        return level.getSharedSpawnPos();
    }
}