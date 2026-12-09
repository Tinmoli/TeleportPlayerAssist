package tpa.mixin;

import java.util.concurrent.CompletableFuture;

import net.minecraft.server.level.ChunkResult;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Accessor for the private {@code ServerChunkCache#getChunkFutureMainThread}.
 *
 * <p>1.21 and newer moved chunk loading behind a non-blocking private method that returns
 * {@code CompletableFuture<ChunkResult<ChunkAccess>>}. 1.20.1 does not need this mixin at all: its
 * {@code getChunkFuture} is public and returns {@code Either}.
 *
 * <p>Upgrade check: {@code javap -p -classpath <minecraft jar> net.minecraft.server.level
 * .ServerChunkCache | grep getChunkFutureMainThread}.
 */
@Mixin(ServerChunkCache.class)
public interface RtpChunkAccess {
    @Invoker("getChunkFutureMainThread")
    CompletableFuture<ChunkResult<ChunkAccess>> requestChunk(
            int x, int z, ChunkStatus status, boolean create);
}
