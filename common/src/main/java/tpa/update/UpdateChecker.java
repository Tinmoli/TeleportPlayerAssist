package tpa.update;

import tpa.compat.Permissions;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import tpa.Constants;
import tpa.TpaMod;
import tpa.config.ConfigManager;
import tpa.language.LanguageManager;
import tpa.util.MessageService;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Optional, opt-out update check against the public Modrinth API.
 *
 * <p>All network traffic happens on a daemon worker thread. Results are handed back to the server
 * thread with {@link MinecraftServer#execute(Runnable)} before any player or chat state is touched.
 * The check is fully disabled by {@code update.enabled=false}; no request is ever issued in that
 * case.
 */
public final class UpdateChecker {
    private static final String PROJECT_SLUG = "teleportplayerassist";
    private static final String ENDPOINT =
            "https://api.modrinth.com/v2/project/" + PROJECT_SLUG + "/version";
    private static final long MANUAL_COOLDOWN_MILLIS = 30_000L;

    private static final AtomicBoolean IN_FLIGHT = new AtomicBoolean(false);
    private static final Set<UUID> NOTIFIED = new HashSet<>();

    private static volatile UpdateInfo latest;
    private static volatile long nextAutomaticCheck;
    private static volatile long lastManualCheck;
    private static ExecutorService executor;

    private UpdateChecker() {}

    /** Clears cached results; called on startup and on {@code /tpareload}. */
    public static void reset() {
        latest = null;
        nextAutomaticCheck = 0L;
        lastManualCheck = 0L;
        synchronized (NOTIFIED) {
            NOTIFIED.clear();
        }
    }

    /**
     * Called once per server tick from the tick hook. Cheap when disabled or when nothing is due.
     */
    public static void tick(MinecraftServer server) {
        if (ConfigManager.CONFIG == null) return;
        if (!ConfigManager.CONFIG.update.enabled) return;
        if (TpaMod.SERVER != server) return;

        notifyPendingPlayers(server);

        // A non-positive interval means "no automatic checks at all": without this guard the
        // next deadline would fall on the very same tick and the server would re-query Modrinth
        // back to back for as long as it runs.
        int intervalMinutes = ConfigManager.CONFIG.update.getCheckIntervalMinutes();
        if (intervalMinutes <= 0) return;

        long now = System.currentTimeMillis();
        if (now < nextAutomaticCheck) return;
        nextAutomaticCheck = now + intervalMinutes * 60_000L;
        schedule(server, null);
    }

    /** Handles {@code /tpaupdate}: forces a check, rate limited to one request per 30 seconds. */
    public static boolean requestCheck(MinecraftServer server, ServerPlayer requester) {
        if (ConfigManager.CONFIG == null) return false;
        if (!ConfigManager.CONFIG.update.enabled) {
            send(
                    requester,
                    LanguageManager.getTranslatedText(
                            "commands.teleport_commands.update.disabled", requester));
            return false;
        }
        long now = System.currentTimeMillis();
        if (now - lastManualCheck < MANUAL_COOLDOWN_MILLIS) {
            send(
                    requester,
                    LanguageManager.getTranslatedText(
                            "commands.teleport_commands.update.cooldown", requester));
            return false;
        }
        lastManualCheck = now;
        send(
                requester,
                LanguageManager.getTranslatedText(
                        "commands.teleport_commands.update.checking", requester));
        schedule(server, requester);
        return true;
    }

    private static void schedule(MinecraftServer server, ServerPlayer requester) {
        if (!IN_FLIGHT.compareAndSet(false, true)) {
            if (requester != null) {
                send(
                        requester,
                        LanguageManager.getTranslatedText(
                                "commands.teleport_commands.update.checking", requester));
            }
            return;
        }
        String gameVersion = server.getServerVersion();
        String loader = localLoader();
        boolean includePrerelease = ConfigManager.CONFIG.update.includePrerelease;
        executor()
                .execute(
                        () -> {
                            UpdateInfo info = null;
                            String failure = null;
                            try {
                                info = fetch(gameVersion, loader, includePrerelease);
                            } catch (Exception exception) {
                                failure = exception.getClass().getSimpleName();
                                Constants.LOGGER.warn(
                                        "Update check against Modrinth failed: {}",
                                        exception.toString());
                            } finally {
                                IN_FLIGHT.set(false);
                            }
                            final UpdateInfo result = info;
                            final String reason = failure;
                            server.execute(() -> apply(server, result, reason, requester));
                        });
    }

    private static void apply(
            MinecraftServer server, UpdateInfo info, String failure, ServerPlayer requester) {
        if (info == null) {
            if (requester != null) {
                String detail = failure == null ? "unknown" : failure;
                send(
                        requester,
                        LanguageManager.getTranslatedText(
                                "commands.teleport_commands.update.failed",
                                requester,
                                Component.literal(detail)));
            }
            return;
        }

        UpdateInfo previous = latest;
        latest = info;
        if (previous == null || !previous.version.equals(info.version)) {
            synchronized (NOTIFIED) {
                NOTIFIED.clear();
            }
        }

        if (!info.isNewerThan(Constants.VERSION)) {
            if (requester != null) {
                send(
                        requester,
                        LanguageManager.getTranslatedText(
                                "commands.teleport_commands.update.latest",
                                requester,
                                Component.literal(Constants.VERSION)));
            }
            return;
        }

        Constants.LOGGER.info(
                "A newer tpa build is available: {} (running {}). Source: {}",
                info.version,
                Constants.VERSION,
                info.source);
        if (requester != null) {
            send(requester, buildNotice(requester, info));
            markNotified(requester);
        }
        notifyPendingPlayers(server);
    }

    /**
     * Tells players that a newer build exists.
     *
     * <p>Two switches with separate meanings:
     * <ul>
     *   <li>{@code update.notifyOnJoin} only gates the hint shown to ordinary players;</li>
     *   <li>{@code update.notifyOperatorsOnly} narrows the whole audience to operators.</li>
     * </ul>
     * An operator notice is an administrative message, so {@code notifyOnJoin=false} must never
     * silence it: turning the player-facing nag off is not the same as telling the admins nothing
     * about an update they are expected to install. The deduplication set still guarantees one
     * notice per player and version.
     */
    private static void notifyPendingPlayers(MinecraftServer server) {
        UpdateInfo info = latest;
        if (info == null || !info.isNewerThan(Constants.VERSION)) return;
        if (ConfigManager.CONFIG == null) return;
        boolean operatorsOnly = ConfigManager.CONFIG.update.isNotifyOperatorsOnly();
        boolean notifyOnJoin = ConfigManager.CONFIG.update.isNotifyOnJoin();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            boolean operator = isOperator(player);
            if (operatorsOnly && !operator) continue;
            // Only the player-facing hint is optional; operators always hear about an update.
            if (!operator && !notifyOnJoin) continue;
            if (isNotified(player)) continue;
            markNotified(player);
            send(player, buildNotice(player, info));
        }
    }

    private static MutableComponent buildNotice(ServerPlayer player, UpdateInfo info) {
        return LanguageManager.getTranslatedText(
                "commands.teleport_commands.update.available",
                player,
                Component.literal(info.version),
                Component.literal(Constants.VERSION),
                Component.literal(info.downloadUrl));
    }

    private static boolean isOperator(ServerPlayer player) {
        return Permissions.isOwner(player.createCommandSourceStack());
    }

    private static boolean isNotified(ServerPlayer player) {
        synchronized (NOTIFIED) {
            return NOTIFIED.contains(player.getUUID());
        }
    }

    private static void markNotified(ServerPlayer player) {
        synchronized (NOTIFIED) {
            NOTIFIED.add(player.getUUID());
        }
    }

    private static void send(ServerPlayer player, MutableComponent message) {
        if (player == null) {
            Constants.LOGGER.info("{}", message.getString());
            return;
        }
        MessageService.sendPlayerMessage(player, message);
    }

    private static UpdateInfo fetch(
            String gameVersion, String loader, boolean includePrerelease)
            throws Exception {
        HttpRequest request =
                HttpRequest.newBuilder(URI.create(ENDPOINT))
                        .timeout(Duration.ofSeconds(15))
                        .header("Accept", "application/json")
                        .header(
                                "User-Agent",
                                "TeleportPlayerAssist/"
                                        + Constants.VERSION
                                        + " (Minecraft "
                                        + gameVersion
                                        + ")")
                        .GET()
                        .build();
        HttpResponse<String> response =
                client().send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() != 200) {
            throw new IllegalStateException("HTTP " + response.statusCode());
        }
        JsonElement parsed = JsonParser.parseString(response.body());
        if (!parsed.isJsonArray()) return null;
        JsonArray versions = parsed.getAsJsonArray();
        UpdateInfo best = null;
        for (JsonElement element : versions) {
            if (!element.isJsonObject()) continue;
            UpdateInfo candidate =
                    toInfo(element.getAsJsonObject(), gameVersion, loader, includePrerelease);
            if (candidate == null) continue;
            if (best == null || candidate.isNewerThan(best.version)) best = candidate;
        }
        return best;
    }

    private static UpdateInfo toInfo(
            JsonObject entry, String gameVersion, String loader, boolean includePrerelease) {
        String version = optString(entry, "version_number");
        if (version.isEmpty()) return null;
        String type = optString(entry, "version_type");
        if (!includePrerelease && !"release".equals(type)) return null;
        // Only this exact Minecraft version and this exact loader: anything else would hand the
        // player a jar that cannot even load.
        if (!matchesGameVersion(entry, gameVersion)) return null;
        if (!matchesLoader(entry, loader)) return null;
        return new UpdateInfo(version, primaryDownload(entry), gameVersion, "modrinth");
    }

    private static String localLoader() {
        return TpaMod.MOD_LOADER == null ? "" : TpaMod.MOD_LOADER;
    }

    /**
     * Only builds published for this very loader count. A build without a {@code loaders} list is
     * rejected too: every Modrinth version carries one, so a silent match would only ever pick up
     * a malformed entry.
     */
    private static boolean matchesLoader(JsonObject entry, String loader) {
        if (loader.isEmpty()) return false;
        JsonElement list = entry.get("loaders");
        if (list == null || !list.isJsonArray()) return false;
        for (JsonElement element : list.getAsJsonArray()) {
            if (!element.isJsonPrimitive()) continue;
            if (loader.equalsIgnoreCase(element.getAsString())) return true;
        }
        return false;
    }

    /** Only builds published for the exact Minecraft version this server runs count. */
    private static boolean matchesGameVersion(JsonObject entry, String gameVersion) {
        if (gameVersion.isEmpty()) return false;
        JsonElement list = entry.get("game_versions");
        if (list == null || !list.isJsonArray()) return false;
        JsonArray versions = list.getAsJsonArray();
        for (JsonElement element : versions) {
            if (element.isJsonPrimitive() && gameVersion.equals(element.getAsString())) return true;
        }
        return false;
    }

    private static String primaryDownload(JsonObject entry) {
        JsonElement files = entry.get("files");
        if (files == null || !files.isJsonArray()) return "";
        JsonArray array = files.getAsJsonArray();
        String fallback = "";
        for (JsonElement element : array) {
            if (!element.isJsonObject()) continue;
            JsonObject file = element.getAsJsonObject();
            String url = optString(file, "url");
            if (url.isEmpty()) continue;
            JsonElement primary = file.get("primary");
            if (primary != null && primary.isJsonPrimitive() && primary.getAsBoolean()) return url;
            if (fallback.isEmpty()) fallback = url;
        }
        return fallback;
    }

    private static String optString(JsonObject object, String key) {
        JsonElement value = object.get(key);
        if (value == null || !value.isJsonPrimitive()) return "";
        return value.getAsString();
    }

    private static HttpClient client() {
        return HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    private static synchronized ExecutorService executor() {
        if (executor == null) {
            executor =
                    Executors.newFixedThreadPool(
                            1,
                            runnable -> {
                                Thread thread = new Thread(runnable, "tpa-update-check");
                                thread.setDaemon(true);
                                return thread;
                            });
        }
        return executor;
    }
}
