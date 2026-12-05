package tpa;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Identity constants.
 *
 * <p>Two different names are in play and they must not be confused:
 * <ul>
 *   <li>{@link #MOD_ID} is the loader-facing identity. It names the jar, the asset namespace and
 *       the mixin configuration, so changing it is safe for players: nothing on disk depends on it.</li>
 *   <li>{@link #DATA_NAMESPACE} is the on-disk identity. Every world already stores its homes,
 *       warps and teleport history under this directory, so it must never change.</li>
 * </ul>
 */
public class Constants {
    public static final String MOD_ID = "teleportplayerassist";
    public static final String MOD_NAME = "Teleport Player Assist";

    /**
     * Directory name under {@code config/} that holds this mod's data.
     *
     * <p>Frozen at the original id: renaming it would orphan every existing installation's homes,
     * warps, death locations and SQLite database.
     */
    public static final String DATA_NAMESPACE = "tpa";

    /** Mod version; injected by the platform entrypoint from the mod metadata. */
    public static String VERSION = "dev";

    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_NAME);
}
