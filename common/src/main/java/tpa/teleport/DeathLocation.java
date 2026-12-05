package tpa.teleport;

import tpa.compat.Ids;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import tpa.TpaMod;

import java.util.Objects;
import java.util.Optional;
import java.util.stream.StreamSupport;

public class DeathLocation {
    private BlockPos pos;
    private String world;
    private final long createdAt;

    public DeathLocation(BlockPos pos, String world, long createdAt) {
        this.pos = pos;
        this.world = world;
        this.createdAt = createdAt;
    }

    public BlockPos getBlockPos() {
        return pos;
    }

    public String getWorldString() {
        return world;
    }

    /** Epoch milliseconds of the death that recorded this location. */
    public long getCreatedAt() {
        return createdAt;
    }

    // function to quickly filter the worlds and get the ServerLevel for the string
    public Optional<ServerLevel> getWorld() {
        return StreamSupport.stream(TpaMod.SERVER.getAllLevels().spliterator(), false)
                .filter(
                        level ->
                                Objects.equals(
                                        Ids.keyId(level.dimension()), this.world))
                .findFirst();
    }
}
