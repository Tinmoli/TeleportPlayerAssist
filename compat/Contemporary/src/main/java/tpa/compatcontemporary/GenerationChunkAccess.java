package tpa.compatcontemporary;

import java.util.concurrent.CompletableFuture;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import tpa.compat.ChunkAccess.Impl;
import tpa.mixin.RtpChunkAccess;

public final class GenerationChunkAccess implements Impl {
   private static final TicketType TICKET = new TicketType(6000L, 2);

   public CompletableFuture<?> requestFull(ServerLevel level, int chunkX, int chunkZ) {
      return ((RtpChunkAccess)level.getChunkSource()).requestChunk(chunkX, chunkZ, ChunkStatus.FULL, true);
   }

   public void addTicket(ServerLevel level, ChunkPos chunk) {
      level.getChunkSource().addTicketWithRadius(TICKET, chunk, 0);
   }

   public void removeTicket(ServerLevel level, ChunkPos chunk) {
      level.getChunkSource().removeTicketWithRadius(TICKET, chunk, 0);
   }
}
