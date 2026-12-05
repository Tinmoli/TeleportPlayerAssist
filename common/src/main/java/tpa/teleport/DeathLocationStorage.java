package tpa.teleport;

import net.minecraft.core.BlockPos;

import tpa.Constants;
import tpa.config.ConfigManager;
import tpa.storage.SqliteStorage;
import tpa.storage.StorageManager;

import java.util.Optional;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory read cache of the last death position per player. The SQLite table
 * death_locations is the source of truth; every mutation commits to disk before the cache
 * changes.
 */
public class DeathLocationStorage {
    private static final ConcurrentHashMap<String, DeathLocation> deathLocations =
            new ConcurrentHashMap<>();

    // filters the deathLocationList and finds the one with the matching player uuid (if there is
    // one)
    public static Optional<DeathLocation> getDeathLocation(String uuid) {
        return Optional.ofNullable(deathLocations.get(uuid));
    }

    // updates the deathLocation of a player, if there is no existing entry it will create a new
    // deathLocation.
    public static void setDeathLocation(String uuid, BlockPos pos, String world) {
        DeathLocation recorded =
                new DeathLocation(pos.immutable(), world, System.currentTimeMillis());
        persist(uuid, recorded);
        deathLocations.put(uuid, recorded);
    }

    /** Removes the cached entry and its persisted row. */
    public static void removeDeathLocation(String uuid) {
        try {
            SqliteStorage.deleteDeathLocation(StorageManager.SQLITE_FILE, uuid);
        } catch (Exception e) {
            Constants.LOGGER.error("Failed to delete death location for {}", uuid, e);
        }
        deathLocations.remove(uuid);
    }

    /**
     * Replaces the cache with the persisted rows, dropping entries older than the configured
     * expiry (0 disables expiry). Called on startup and on /tpareload.
     */
    public static void loadFromDatabase() {
        long expireSeconds =
                ConfigManager.CONFIG == null ? 0 : ConfigManager.CONFIG.back.getDeathExpireSeconds();
        try {
            Map<String, DeathLocation> loaded = new HashMap<>();
            loaded.putAll(
                    SqliteStorage.loadDeathLocations(StorageManager.SQLITE_FILE, expireSeconds));
            deathLocations.clear();
            deathLocations.putAll(loaded);
        } catch (Exception e) {
            Constants.LOGGER.error("Failed to load death locations from SQLite", e);
        }
    }

    private static void persist(String uuid, DeathLocation location) {
        try {
            SqliteStorage.saveDeathLocation(
                    StorageManager.SQLITE_FILE,
                    uuid,
                    location.getWorldString(),
                    location.getBlockPos().getX(),
                    location.getBlockPos().getY(),
                    location.getBlockPos().getZ(),
                    location.getCreatedAt());
        } catch (Exception e) {
            Constants.LOGGER.error("Failed to persist death location for {}", uuid, e);
        }
    }
}
