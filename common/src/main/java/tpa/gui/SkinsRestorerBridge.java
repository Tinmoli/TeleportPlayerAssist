package tpa.gui;

import com.mojang.authlib.GameProfile;

import net.minecraft.server.level.ServerPlayer;

import tpa.Constants;
import tpa.compat.Profiles;

import java.lang.reflect.Method;

/**
 * Reads a skin from SkinsRestorer when that plugin is installed.
 *
 * <p>The API is reached by reflection so the mod keeps no compile or runtime dependency on it:
 * when the plugin is absent every lookup returns {@code null} and the caller falls through to the
 * next source. SkinsRestorer is authoritative on servers that run it, because it also knows skins
 * for offline players that no Mojang lookup could resolve.
 */
final class SkinsRestorerBridge {

    /** Class that exposes the provider lookup in SkinsRestorer 14 and newer. */
    private static final String PROVIDER_CLASS = "net.skinsrestorer.api.SkinsRestorerProvider";

    /** Resolved once; {@link #UNAVAILABLE} marks a definitive absence. */
    private static Method getPlayerStorage;
    private static Method getSkinForPlayer;
    private static Method getSkinIdOfPlayer;
    private static boolean resolved;

    private SkinsRestorerBridge() {}

    /**
     * Returns a textures-bearing profile for the player, or {@code null} when SkinsRestorer is
     * absent, not ready, or has no skin for them.
     */
    static GameProfile lookup(ServerPlayer player) {
        if (player == null) return null;
        resolve();
        if (getSkinForPlayer == null) return null;
        try {
            Object api = providerApi();
            if (api == null) return null;
            Object skinStorage = getPlayerStorage.invoke(api);
            if (skinStorage == null) return null;
            Object skinId = getSkinIdOfPlayer.invoke(skinStorage, Profiles.id(player.getGameProfile()));
            if (skinId == null) return null;
            Object skinProperty = getSkinForPlayer.invoke(skinStorage, skinId);
            if (skinProperty == null) return null;

            String value = (String) skinProperty.getClass().getMethod("getValue").invoke(skinProperty);
            String signature =
                    (String) skinProperty.getClass().getMethod("getSignature").invoke(skinProperty);
            if (value == null) return null;

            GameProfile profile =
                    new GameProfile(Profiles.id(player.getGameProfile()), Profiles.name(player.getGameProfile()));
            var property = signature == null
                    ? new com.mojang.authlib.properties.Property("textures", value)
                    : new com.mojang.authlib.properties.Property("textures", value, signature);
            Profiles.properties(profile).put("textures", property);
            return profile;
        } catch (Throwable throwable) {
            // A version mismatch must never break the GUI; fall back to the other sources.
            Constants.LOGGER.debug("SkinsRestorer lookup failed: {}", throwable.toString());
            return null;
        }
    }

    private static Object providerApi() throws Exception {
        Class<?> provider = Class.forName(PROVIDER_CLASS);
        Method get = provider.getMethod("get");
        return get.invoke(null);
    }

    /** Resolves the reflective handles once. */
    private static synchronized void resolve() {
        if (resolved) return;
        resolved = true;
        try {
            Class<?> provider = Class.forName(PROVIDER_CLASS);
            Object api = provider.getMethod("get").invoke(null);
            if (api == null) {
                Constants.LOGGER.debug(
                        "SkinsRestorer is present but not ready; skins will use the fallback path.");
                return;
            }
            Method storageGetter = api.getClass().getMethod("getPlayerStorage");
            Object storage = storageGetter.invoke(api);
            if (storage == null) return;

            getPlayerStorage = storageGetter;
            getSkinIdOfPlayer = storage.getClass()
                    .getMethod("getSkinIdOfPlayer", java.util.UUID.class);
            getSkinForPlayer = storage.getClass().getMethod("getSkinForPlayer", String.class);
            Constants.LOGGER.info("SkinsRestorer detected; player heads will use its skins.");
        } catch (ClassNotFoundException absent) {
            // Not installed: nothing to do.
        } catch (Throwable throwable) {
            Constants.LOGGER.debug("SkinsRestorer bridge unavailable: {}", throwable.toString());
        }
    }
}