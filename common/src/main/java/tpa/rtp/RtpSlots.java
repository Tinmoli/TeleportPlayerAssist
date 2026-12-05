package tpa.rtp;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** Main-thread admission control for the requests currently searching. */
final class RtpSlots<T> {
    private final Map<UUID, T> entries = new LinkedHashMap<>();

    boolean containsKey(UUID id) {
        return entries.containsKey(id);
    }

    int size() {
        return entries.size();
    }

    Collection<T> values() {
        return entries.values();
    }

    boolean acquire(UUID id, T value, int limit) {
        if (entries.size() >= limit || entries.containsKey(id)) return false;
        entries.put(id, value);
        return true;
    }

    /**
     * Frees the slot. Abandoned chunk loads are cancelled instead of being waited for: the request
     * already dropped its tickets, and holding the slot until a chunk that will never be used
     * finishes loading would lock the player out of every further attempt.
     */
    boolean release(UUID id, T value, CompletableFuture<?>... work) {
        for (var future : work) if (future != null && !future.isDone()) future.cancel(true);
        return entries.remove(id, value);
    }

    void clear() {
        entries.clear();
    }
}
