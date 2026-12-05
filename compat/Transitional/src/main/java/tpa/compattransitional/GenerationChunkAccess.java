package tpa.compattransitional;

import java.util.concurrent.CompletableFuture;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;

import tpa.compat.ChunkAccess.Impl;
import tpa.mixin.RtpChunkAccess;

/**
 * 1.21 - 1.21.11 chunk access.
 *
 * <p>Chunk loading moved behind the private {@code getChunkFutureMainThread}, reached through the
 * {@link RtpChunkAccess} invoker mixin. Tickets use the built-in {@code TicketType.FORCED} constant
 * because the ticket type constructor is no longer accessible.
 */
public final class GenerationChunkAccess implements Impl {

    @Override
    public CompletableFuture<?> requestFull(ServerLevel level, int chunkX, int chunkZ) {
        return ((RtpChunkAccess) (Object) level.getChunkSource())
                .requestChunk(chunkX, chunkZ, net.minecraft.world.level.chunk.status.ChunkStatus.FULL, true);
    }

    @Override
    public void addTicket(ServerLevel level, ChunkPos chunk) {
        level.getChunkSource().addRegionTicket(TicketType.FORCED, chunk, 1, chunk);
    }

    @Override
    public void removeTicket(ServerLevel level, ChunkPos chunk) {
        level.getChunkSource().removeRegionTicket(TicketType.FORCED, chunk, 1, chunk);
    }
}