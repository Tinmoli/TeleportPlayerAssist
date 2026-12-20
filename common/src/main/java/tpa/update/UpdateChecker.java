package tpa.update;

import tpa.compat.Chat;
import tpa.compat.Permissions;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import tpa.Constants;
import tpa.TpaMod;
import tpa.config.ConfigManager;
import tpa.language.LanguageManager;
import tpa.util.MessageService;

import java.net.ConnectException;
import java.net.URI;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.net.ssl.SSLException;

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
    private static final String MODRINTH_URL = "https://modrinth.com/mod/" + PROJECT_SLUG;
    private static final String GITHUB_URL =
            "https://github.com/Tinmoli/TeleportPlayerAssist";
    private static final Set<UUID> NOTIFIED = new HashSet<>();

    private static volatile UpdateInfo latest;
    private static volatile boolean automaticCheckStarted;
    private static ExecutorService executor;

    private UpdateChecker() {}

    /** Clears cached results and arms the passive check for this server start. */
    public static void reset() {
        latest = null;
        automaticCheckStarted = false;
        synchronized (NOTIFIED) {
            NOTIFIED.clear();
        }
    }

    /**
     * Clears cached results on {@code /tpareload} without arming another passive check; the passive
     * check belongs to server startup only. Manual checks are unaffected.
     */
    public static void resetForReload() {
        latest = null;
        synchronized (NOTIFIED) {
            NOTIFIED.clear();
        }
    }

    /**
     * Called once per server tick from the tick hook. Runs the passive check once after startup
     * (the first tick where updates are enabled); later ticks only deliver pending join notices.
     */
    public static void tick(MinecraftServer server) {
        if (ConfigManager.CONFIG == null) return;
        if (!ConfigManager.CONFIG.update.enabled) return;
        if (TpaMod.SERVER != server) return;

        notifyPendingPlayers(server);

        if (automaticCheckStarted) return;
        automaticCheckStarted = true;
        schedule(server, null, false);
    }

    /**
     * Handles {@code /tpaupdate}: asks for a fresh check immediately. Manual checks are never
     * throttled; every call is queued and answered with its own result.
     */
    public static boolean requestCheck(MinecraftServer server, ServerPlayer requester) {
        if (ConfigManager.CONFIG == null) return false;
        if (!ConfigManager.CONFIG.update.enabled) {
            send(
                    requester,
                    inlineMessage(
                            requester,
                            "commands.teleport_commands.update.disabled",
                            ChatFormatting.GRAY));
            return false;
        }
        send(
                requester,
                inlineMessage(
                        requester,
                        "commands.teleport_commands.update.checking",
                        ChatFormatting.GRAY,
                        ChatFormatting.ITALIC));
        schedule(server, requester, true);
        return true;
    }

    /** One-line status with the shared gold header, used for checking and disabled replies. */
    private static MutableComponent inlineMessage(
            ServerPlayer requester, String key, ChatFormatting... styles) {
        return Component.empty()
                .append(header(requester))
                .append(Component.literal(" "))
                .append(LanguageManager.getTranslatedText(key, requester).withStyle(styles));
    }

    private static MutableComponent header(ServerPlayer requester) {
        return LanguageManager.getTranslatedText(
                        "commands.teleport_commands.update.header", requester)
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
    }

    /**
     * Builds the result card: title, status, then version/loader details and project links.
     *
     * <p>Order: remote version (when one was found), local version, game version, loader, then
     * Modrinth and GitHub each on its own line. Without a remote version the links follow the
     * local-version block, so every outcome shares the same layout.
     */
    private static MutableComponent resultCard(
            ServerPlayer requester,
            String statusKey,
            ChatFormatting statusColor,
            String remoteVersion,
            String gameVersion,
            String loader,
            MutableComponent... statusArgs) {
        MutableComponent root = Component.empty();
        root.append(header(requester));
        root.append(Component.literal("\n"));
        root.append(
                LanguageManager.getTranslatedText(statusKey, requester, statusArgs)
                        .withStyle(statusColor));
        if (remoteVersion != null && !remoteVersion.isEmpty()) {
            appendDetail(
                    root,
                    requester,
                    "commands.teleport_commands.update.label.remote",
                    remoteVersion,
                    ChatFormatting.GOLD);
        }
        appendDetail(
                root,
                requester,
                "commands.teleport_commands.update.label.local",
                Constants.VERSION,
                ChatFormatting.AQUA);
        appendDetail(
                root,
                requester,
                "commands.teleport_commands.update.label.game",
                gameVersion,
                ChatFormatting.WHITE);
        appendDetail(
                root,
                requester,
                "commands.teleport_commands.update.label.loader",
                loader,
                ChatFormatting.WHITE);
        appendLink(
                root,
                requester,
                "commands.teleport_commands.update.label.modrinth",
                MODRINTH_URL);
        appendLink(root, requester, "commands.teleport_commands.update.label.github", GITHUB_URL);
        return root;
    }

    private static void appendDetail(
            MutableComponent root,
            ServerPlayer requester,
            String labelKey,
            String value,
            ChatFormatting valueColor) {
        root.append(Component.literal("\n  "));
        root.append(
                LanguageManager.getTranslatedText(labelKey, requester)
                        .withStyle(ChatFormatting.GRAY));
        root.append(Component.literal(value).withStyle(valueColor));
    }

    private static void appendLink(
            MutableComponent root, ServerPlayer requester, String labelKey, String url) {
        root.append(Component.literal("\n  "));
        root.append(
                LanguageManager.getTranslatedText(labelKey, requester)
                        .withStyle(ChatFormatting.GRAY));
        MutableComponent link =
                Component.literal(url).withStyle(ChatFormatting.AQUA, ChatFormatting.UNDERLINE);
        root.append(Chat.openUrl(link, url));
    }

    private static void schedule(
            MinecraftServer server, ServerPlayer requester, boolean manual) {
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
                                failure = failureDetail(exception);
                                Constants.LOGGER.warn(
                                        "Update check against Modrinth failed: {}",
                                        exception.toString());
                            }
                            final UpdateInfo result = info;
                            final String reason = failure;
                            server.execute(
                                    () ->
                                            apply(
                                                    server,
                                                    result,
                                                    reason,
                                                    requester,
                                                    manual,
                                                    gameVersion,
                                                    loader));
                        });
    }

    /** Short, readable reason for the failure message; full details stay in the server log. */
    private static String failureDetail(Exception exception) {
        if (exception instanceof HttpTimeoutException) return "timeout";
        if (exception instanceof ConnectException) return "connection";
        if (exception instanceof UnknownHostException) return "dns";
        if (exception instanceof SSLException) return "tls";
        if (exception instanceof JsonParseException) return "invalid response";
        String message = exception.getMessage();
        if (exception instanceof IllegalStateException && message != null) {
            if (message.startsWith("HTTP ")) return message;
            if (message.startsWith("Unexpected response")) return "invalid response";
        }
        return exception.getClass().getSimpleName();
    }

    private static void apply(
            MinecraftServer server,
            UpdateInfo info,
            String failure,
            ServerPlayer requester,
            boolean manual,
            String gameVersion,
            String loader) {
        // A manual check from the server console has no player to answer, so the card is written
        // to the log instead. Automatic checks keep their concise log lines.
        boolean consoleReply = manual && requester == null;
        if (info == null) {
            if (failure == null) {
                // The API answered normally but has nothing published for this exact game version
                // and loader yet. That is an expected state before a release is uploaded, not a
                // network failure.
                Constants.LOGGER.info(
                        "No published tpa build matches Minecraft {} on {}; local version is {}.",
                        gameVersion,
                        loader,
                        Constants.VERSION);
                if (requester != null || consoleReply) {
                    send(
                            requester,
                            resultCard(
                                    requester,
                                    "commands.teleport_commands.update.status.not_found",
                                    ChatFormatting.YELLOW,
                                    null,
                                    gameVersion,
                                    loader));
                }
            } else if (requester != null || consoleReply) {
                send(
                        requester,
                        resultCard(
                                requester,
                                "commands.teleport_commands.update.status.failed",
                                ChatFormatting.RED,
                                null,
                                gameVersion,
                                loader,
                                Component.literal(failure)));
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
            if (consoleReply) {
                send(
                        null,
                        resultCard(
                                null,
                                "commands.teleport_commands.update.status.latest",
                                ChatFormatting.GREEN,
                                info.version,
                                gameVersion,
                                loader));
                return;
            }
            Constants.LOGGER.info(
                    "Update check finished: running {}; latest published {}.",
                    Constants.VERSION,
                    info.version);
            if (requester != null) {
                send(
                        requester,
                        resultCard(
                                requester,
                                "commands.teleport_commands.update.status.latest",
                                ChatFormatting.GREEN,
                                info.version,
                                gameVersion,
                                loader));
            }
            return;
        }

        if (consoleReply) {
            send(null, buildNotice(null, info));
        } else {
            Constants.LOGGER.info(
                    "A newer tpa build is available: {} (running {}). Source: {}",
                    info.version,
                    Constants.VERSION,
                    info.source);
            if (requester != null) {
                send(requester, buildNotice(requester, info));
                markNotified(requester);
            }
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
        return resultCard(
                player,
                "commands.teleport_commands.update.status.available",
                ChatFormatting.GREEN,
                info.version,
                info.gameVersion,
                localLoader());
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
        if (!parsed.isJsonArray()) {
            throw new IllegalStateException("Unexpected response: expected a JSON array of versions");
        }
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
