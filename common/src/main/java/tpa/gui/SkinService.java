package tpa.gui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;

import net.minecraft.server.level.ServerPlayer;

import tpa.Constants;
import tpa.TpaMod;
import tpa.compat.Profiles;
import tpa.config.ConfigManager;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Resolves the skin profile shown on a player head.
 *
 * <p>Resolution order:
 * <ol>
 *   <li><b>Own profile</b>: on an online-mode server the profile already carries the textures
 *       property, so nothing else is needed.</li>
 *   <li><b>SkinsRestorer</b>: when that plugin is installed it is the authority for skins and may
 *       cover offline players too, so its answer wins over any lookup.</li>
 *   <li><b>Mojang by name</b>: an offline-mode server stamps a locally generated UUID that does
 *       not match the Mojang account, so the lookup goes by name. Results are cached on disk and
 *       resolved off the server thread.</li>
 *   <li><b>Default head</b>: when every source fails.</li>
 * </ol>
 *
 * <p>Nothing here blocks the server thread: a cache miss returns the player profile immediately and
 * the lookup fills the cache in the background for the next GUI build.
 */
public final class SkinService {

    private static final String PROFILE_BY_NAME = "https://api.mojang.com/users/profiles/minecraft/";
    private static final String PROFILE_BY_ID = "https://sessionserver.mojang.com/session/minecraft/profile/";
    private static final long NEGATIVE_TTL_MILLIS = Duration.ofMinutes(30).toMillis();
    private static final long RATE_LIMIT_BACKOFF_MILLIS = Duration.ofMinutes(5).toMillis();

    private static final Map<String, Entry> CACHE = new ConcurrentHashMap<>();
    private static final Map<String, Boolean> IN_FLIGHT = new ConcurrentHashMap<>();
    private static final AtomicLong RATE_LIMITED_UNTIL = new AtomicLong(0);

    private static ExecutorService executor;
    private static Path cacheDirectory;
    private static HttpClient client;

    private SkinService() {}

    private record Entry(GameProfile profile, long expiresAt) {}

    /** Prepares the cache directory. Called once during mod initialisation. */
    public static synchronized void initialize() {
        cacheDirectory = TpaMod.CONFIG_DIR.resolve("skins");
        try {
            Files.createDirectories(cacheDirectory);
        } catch (Exception exception) {
            Constants.LOGGER.warn("Could not create the skin cache directory: {}",
                    exception.toString());
            cacheDirectory = null;
        }
    }

    /**
     * Returns the profile to render for {@code target}.
     *
     * <p>On a cache miss this returns the player profile and continues the lookup in the
     * background, so a GUI build never waits for the network.
     */
    public static GameProfile resolve(ServerPlayer target) {
        if (target == null) return null;
        try {
            GameProfile own = target.getGameProfile();
            if (own == null) return null;
            if (Profiles.hasTextures(own)) return own;

            var config = ConfigManager.CONFIG == null ? null : ConfigManager.CONFIG.skin;
            if (config == null || !config.isEnabled()) return own;

            GameProfile external = SkinsRestorerBridge.lookup(target);
            if (external != null) return external;

            if (!config.isLookupOfflinePlayers()) return own;
            String name = Profiles.name(own);
            if (name == null || name.isEmpty()) return own;

            Entry cached = CACHE.get(name);
            long now = System.currentTimeMillis();
            if (cached != null && cached.expiresAt() > now) {
                return cached.profile() != null ? cached.profile() : own;
            }
            requestLookup(name);
            return own;
        } catch (Exception exception) {
            Constants.LOGGER.warn("Could not resolve the skin profile for a player head: {}",
                    exception.toString());
            return null;
        }
    }

    private static void requestLookup(String name) {
        if (executor == null) {
            executor = Executors.newSingleThreadExecutor(runnable -> {
                Thread thread = new Thread(runnable, "tpa-skin-lookup");
                thread.setDaemon(true);
                return thread;
            });
        }
        if (IN_FLIGHT.putIfAbsent(name, Boolean.TRUE) != null) return;
        executor.execute(() -> {
            try {
                lookup(name);
            } finally {
                IN_FLIGHT.remove(name);
            }
        });
    }

    private static void lookup(String name) {
        long now = System.currentTimeMillis();
        if (now < RATE_LIMITED_UNTIL.get()) return;
        Entry disk = readDiskCache(name);
        if (disk != null) {
            CACHE.put(name, disk);
            return;
        }
        try {
            String encoded = URLEncoder.encode(name, StandardCharsets.UTF_8);
            String body = fetch(PROFILE_BY_NAME + encoded);
            JsonObject json = body == null ? null : JsonParser.parseString(body).getAsJsonObject();
            String id = json != null && json.has("id") ? json.get("id").getAsString() : null;
            if (id == null) {
                CACHE.put(name, new Entry(null, now + NEGATIVE_TTL_MILLIS));
                return;
            }
            String textures = fetchTextures(id);
            if (textures == null) {
                CACHE.put(name, new Entry(null, now + NEGATIVE_TTL_MILLIS));
                return;
            }
            GameProfile profile = buildProfile(name, id, textures);
            if (profile == null) {
                CACHE.put(name, new Entry(null, now + NEGATIVE_TTL_MILLIS));
                return;
            }
            long expiresAt = now + ttlMillis();
            CACHE.put(name, new Entry(profile, expiresAt));
            writeDiskCache(name, profile, expiresAt);
        } catch (RateLimitedException limited) {
            RATE_LIMITED_UNTIL.set(System.currentTimeMillis() + RATE_LIMIT_BACKOFF_MILLIS);
            Constants.LOGGER.debug("Mojang rate limited the skin lookup; backing off.");
        } catch (Exception exception) {
            Constants.LOGGER.debug("Skin lookup for {} failed: {}", name, exception.toString());
        }
    }

    private static String fetchTextures(String id) throws Exception {
        String body = fetch(PROFILE_BY_ID + id);
        if (body == null) return null;
        JsonObject json = JsonParser.parseString(body).getAsJsonObject();
        if (!json.has("properties")) return null;
        JsonArray properties = json.getAsJsonArray("properties");
        for (var element : properties) {
            JsonObject property = element.getAsJsonObject();
            if (!"textures".equals(property.get("name").getAsString())) continue;
            String value = property.get("value").getAsString();
            String signature = property.has("signature")
                    ? property.get("signature").getAsString()
                    : null;
            return signature == null ? value : value + ";;" + signature;
        }
        return null;
    }

    private static GameProfile buildProfile(String name, String dashedId, String textures) {
        String withDashes = dashedId.replaceFirst(
                "(\\p{XDigit}{8})(\\p{XDigit}{4})(\\p{XDigit}{4})(\\p{XDigit}{4})(\\p{XDigit}+)",
                "$1-$2-$3-$4-$5");
        UUID id;
        try {
            id = UUID.fromString(withDashes);
        } catch (IllegalArgumentException malformed) {
            return null;
        }
        GameProfile profile = new GameProfile(id, name);
        int separator = textures.indexOf(";;");
        if (separator > 0) {
            Profiles.properties(profile)
                    .put("textures",
                            new Property("textures", textures.substring(0, separator),
                                    textures.substring(separator + 2)));
        } else {
            Profiles.properties(profile).put("textures", new Property("textures", textures));
        }
        return profile;
    }

    private static String fetch(String url) throws Exception {
        if (client == null) {
            client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(5))
                    .followRedirects(HttpClient.Redirect.NORMAL)
                    .build();
        }
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(8))
                .header("Accept", "application/json")
                .GET()
                .build();
        HttpResponse<String> response =
                client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 429) throw new RateLimitedException();
        if (response.statusCode() != 200) return null;
        return response.body();
    }

    private static long ttlMillis() {
        var config = ConfigManager.CONFIG == null ? null : ConfigManager.CONFIG.skin;
        int seconds = config == null ? 86400 : config.getCacheSeconds();
        return seconds <= 0 ? Long.MAX_VALUE / 2 : seconds * 1000L;
    }

    private static Path cacheFile(String name) {
        return cacheDirectory == null
                ? null
                : cacheDirectory.resolve(name.toLowerCase(Locale.ROOT) + ".json");
    }

    private static void writeDiskCache(String name, GameProfile profile, long expiresAt) {
        Path file = cacheFile(name);
        if (file == null || profile == null) return;
        try {
            JsonObject json = new JsonObject();
            json.addProperty("id", Profiles.id(profile).toString());
            json.addProperty("name", Profiles.name(profile));
            json.addProperty("expiresAt", expiresAt);
            var textures = Profiles.properties(profile).get("textures");
            if (textures != null && !textures.isEmpty()) {
                var property = textures.iterator().next();
                json.addProperty("value", Profiles.propertyValue(property));
                if (Profiles.propertySignature(property) != null) {
                    json.addProperty("signature", Profiles.propertySignature(property));
                }
            }
            Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(temporary, json.toString(), StandardCharsets.UTF_8);
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception exception) {
            Constants.LOGGER.debug("Could not write the skin cache for {}: {}", name,
                    exception.toString());
        }
    }

    private static Entry readDiskCache(String name) {
        Path file = cacheFile(name);
        if (file == null || !Files.isRegularFile(file)) return null;
        try {
            JsonObject json =
                    JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8))
                            .getAsJsonObject();
            long expiresAt = json.get("expiresAt").getAsLong();
            if (expiresAt <= System.currentTimeMillis()) return null;
            String value = json.has("value") ? json.get("value").getAsString() : null;
            if (value == null) return new Entry(null, expiresAt);
            String textures =
                    json.has("signature")
                            ? value + ";;" + json.get("signature").getAsString()
                            : value;
            GameProfile profile =
                    buildProfile(
                            json.get("name").getAsString(),
                            json.get("id").getAsString(),
                            textures);
            return new Entry(profile, expiresAt);
        } catch (Exception exception) {
            return null;
        }
    }

    /** Signals a 429 from the profile API. */
    private static final class RateLimitedException extends Exception {}
}