package tpa.compatlegacyera;

import java.util.concurrent.CompletableFuture;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;

import tpa.compat.ChunkAccess.Impl;

/**
 * 1.20.1 chunk access.
 *
 * <p>{@code ServerChunkCache#getChunkFuture} is public here and returns a future of
 * {@code Either<ChunkAccess, ChunkLoadingFailure>}, so no mixin is needed. Tickets use the
 * built-in {@code TicketType.FORCED} constant.
 */
public final class GenerationChunkAccess implements Impl {

    @Override
    public CompletableFuture<?> requestFull(ServerLevel level, int chunkX, int chunkZ) {
        return level.getChunkSource()
                .getChunkFuture(chunkX, chunkZ, net.minecraft.world.level.chunk.ChunkStatus.FULL, true);
    }

    @Override
    public void addTicket(ServerLevel level, ChunkPos chunk) {
        level.getChunkSource()
                .addRegionTicket(
                        net.minecraft.server.level.TicketType.FORCED, chunk, 1, chunk);
    }

    @Override
    public void removeTicket(ServerLevel level, ChunkPos chunk) {
        level.getChunkSource()
                .removeRegionTicket(
                        net.minecraft.server.level.TicketType.FORCED, chunk, 1, chunk);
    }
}
