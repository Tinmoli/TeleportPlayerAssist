package tpa.compat;

import java.util.concurrent.CompletableFuture;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

/**
 * Non-blocking chunk access.
 *
 * <p>The entry point moved between generations: 1.20.1 returns
 * {@code CompletableFuture<Either<ChunkAccess, ChunkLoadingFailure>>} from a public method,
 * 1.21+ return {@code CompletableFuture<ChunkResult<ChunkAccess>>} from a private one that must be
 * reached through a mixin. Callers only need "a future that settles when the chunk is ready", so
 * the concrete type stays hidden behind this interface.
 */
public final class ChunkAccess {

    public interface Impl {

        /** Requests a fully generated chunk; the future settles when loading finishes. */
        CompletableFuture<?> requestFull(ServerLevel level, int chunkX, int chunkZ);

        /** Keeps the chunk loaded while the request is in flight. */
        void addTicket(ServerLevel level, ChunkPos chunk);

        /** Releases the ticket acquired by {@link #addTicket}. */
        void removeTicket(ServerLevel level, ChunkPos chunk);
    }

    private static Impl impl;

    public static void setImpl(Impl value) {
        impl = value;
    }

    private static Impl impl() {
        if (impl == null) {
            throw new IllegalStateException("ChunkAccess compat not registered");
        }
        return impl;
    }

    public static CompletableFuture<?> requestFull(ServerLevel level, int chunkX, int chunkZ) {
        return impl().requestFull(level, chunkX, chunkZ);
    }

    public static void addTicket(ServerLevel level, ChunkPos chunk) {
        impl().addTicket(level, chunk);
    }

    public static void removeTicket(ServerLevel level, ChunkPos chunk) {
        impl().removeTicket(level, chunk);
    }
}
