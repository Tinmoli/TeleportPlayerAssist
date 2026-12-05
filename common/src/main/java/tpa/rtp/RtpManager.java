package tpa.rtp;

import tpa.compat.ChunkAccess;
import tpa.compat.Ids;
import tpa.compat.World;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

import tpa.Constants;
import tpa.TpaMod;
import tpa.config.ConfigManager;
import tpa.config.ModConfig;
import tpa.language.LanguageManager;
import tpa.teleport.TeleportService;
import tpa.util.MessageService;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;

/** Request state and all world/player access belong exclusively to the server thread. */
public final class RtpManager {
    private static final RtpSlots<Request> active = new RtpSlots<>();
    private static final Map<UUID, Long> cooldowns = new HashMap<>();
    private static long lastTick, pauseUntil;

    /** 搜索提示的重发间隔；只重复同一句话，不带次数与耗时。 */
    private static final long SEARCH_NOTICE_INTERVAL_MS = 3_000L;
    /** 服务器 tick 抖动超过该值才视为卡顿，避免正常卡顿就把搜索整体停掉。 */
    private static final long TICK_JITTER_THRESHOLD_MS = 500L;
    /** 判定卡顿后只退避这么短的时间，让搜索尽快继续。 */
    private static final long TICK_JITTER_PAUSE_MS = 300L;

    /** 一个已申请区块票据、正在等待生成的候选位置。 */
    private static final class Pending {
        final RtpTerrainProfile.Candidate candidate;
        final int chunkX, chunkZ;
        final long readyBy;
        final CompletableFuture<?> loading;
        boolean ticket;

        Pending(
                RtpTerrainProfile.Candidate candidate,
                int chunkX,
                int chunkZ,
                long readyBy,
                CompletableFuture<?> loading,
                boolean ticket) {
            this.candidate = candidate;
            this.chunkX = chunkX;
            this.chunkZ = chunkZ;
            this.readyBy = readyBy;
            this.loading = loading;
            this.ticket = ticket;
        }
    }

    private static final class Request {
        final ServerPlayer player;
        final ServerLevel world, origin;
        final ModConfig.Rtp config;
        final int centerX, centerZ, minRange, maxRange;
        final boolean interior;
        final List<String> floors, biomes;
        final long deadline;
        final List<Pending> pending = new ArrayList<>();
        long nextNotice;
        boolean finished;

        Request(ServerPlayer player, ServerLevel world, long time) {
            this.player = player;
            this.world = world;
            origin = (ServerLevel) player.level();
            config = ConfigManager.CONFIG.rtp;
            BlockPos spawn = World.spawn(world);
            centerX = spawn.getX();
            centerZ = spawn.getZ();
            minRange = config.getMinRange();
            maxRange = config.getMaxRange();
            // 有顶层的维度（下界一类）必须从上往下找落脚点，其它维度按地表处理。
            interior = world.dimensionType().hasCeiling();
            floors = List.copyOf(config.floorBlacklist);
            biomes = List.copyOf(config.biomeBlacklist);
            deadline = time + config.getSearchDeadlineMillis();
            nextNotice = time + SEARCH_NOTICE_INTERVAL_MS;
        }
    }

    private static long now() {
        return System.nanoTime() / 1_000_000;
    }

    private static void message(
            ServerPlayer player, String key, boolean overlay, MutableComponent... args) {
        MessageService.sendPlayerMessage(
                player,
                LanguageManager.getTranslatedText(
                        "commands.teleport_commands.rtp." + key, player, args),
                overlay);
    }

    /** 请求被拒绝（还没开始搜索）：走聊天栏，保证玩家看得到。 */
    private static void notice(ServerPlayer player, String key) {
        message(player, key, false);
    }

    /** 搜索结果：走动作栏，和搜索提示同一处显示，不往聊天栏里灌消息。 */
    private static void result(ServerPlayer player, String key) {
        message(player, key, true);
    }

    /** 搜索中的唯一提示：正在寻找传送点。走动作栏，不带计数与耗时。 */
    private static void searching(Request request) {
        message(request.player, "searching", true);
    }

    public static void request(ServerPlayer player, ServerLevel world) {
        var config = ConfigManager.CONFIG.rtp;
        if (!config.worlds.isEmpty() && !config.worlds.contains(Ids.keyId(world.dimension()))) {
            notice(player, "world_disabled");
            return;
        }
        long time = now();
        if (active.containsKey(player.getUUID())) {
            notice(player, "pending");
            return;
        }
        if (config.cooldownEnabled && cooldowns.getOrDefault(player.getUUID(), 0L) > time) {
            message(
                    player,
                    "cooldown_left",
                    false,
                    Component.literal(
                            String.valueOf(
                                    (cooldowns.get(player.getUUID()) - time + 999) / 1000)));
            return;
        }
        // Draining timed-out loads still count: they cannot bypass admission control.
        if (active.size() >= config.maxConcurrentLoads) {
            notice(player, "busy_now");
            return;
        }
        Request request = new Request(player, world, time);
        active.acquire(player.getUUID(), request, config.maxConcurrentLoads);
        searching(request);
    }

    public static void tick(MinecraftServer server) {
        if (TpaMod.SERVER != server || ConfigManager.CONFIG == null) return;
        long time = now();
        if (lastTick != 0 && time - lastTick > TICK_JITTER_THRESHOLD_MS)
            pauseUntil = time + TICK_JITTER_PAUSE_MS;
        lastTick = time;
        cooldowns.entrySet().removeIf(e -> e.getValue() <= time);
        for (Request request : new ArrayList<>(active.values())) {
            try {
                if (!request.finished) {
                    boolean disconnected =
                            server.getPlayerList().getPlayer(request.player.getUUID())
                                    != request.player;
                    if (disconnected
                            || !request.player.isAlive()
                            || request.player.level() != request.origin
                            || !ConfigManager.CONFIG.rtp.enabled)
                        finish(request, disconnected ? null : "cancelled", false, time);
                    else if (time >= request.deadline) finish(request, "failed", false, time);
                }
                if (request.finished) {
                    drain(request);
                    continue;
                }
                if (time >= request.nextNotice) {
                    searching(request);
                    request.nextNotice = time + SEARCH_NOTICE_INTERVAL_MS;
                }
                advance(request, time);
            } catch (Exception exception) {
                Constants.LOGGER.error("RTP request failed", exception);
                finish(request, "failed", false, time);
                drain(request);
            }
        }
    }

    /**
     * Keeps a small pipeline of candidates in flight: every tick the finished loads are checked,
     * the first safe one is taken, and new candidates are queued so chunk generation overlaps.
     */
    private static void advance(Request request, long time) {
        for (Iterator<Pending> iterator = request.pending.iterator(); iterator.hasNext(); ) {
            Pending pending = iterator.next();
            if (!pending.loading.isDone()) {
                if (time < pending.readyBy) continue;
                iterator.remove();
                discard(request, pending);
                continue;
            }
            iterator.remove();
            if (teleportIfSafe(request, pending, time)) return;
            discard(request, pending);
        }
        if (time < pauseUntil) return;
        int created = 0;
        while (request.pending.size() < request.config.getPipelineDepth()
                && created < request.config.getAttemptsPerTick()
                && time < request.deadline) {
            created++;
            enqueue(request, time);
        }
    }

    /** Adds one freshly generated candidate to the pipeline; false when it cannot be used. */
    private static boolean enqueue(Request request, long time) {
        RtpTerrainProfile.Candidate candidate =
                RtpTerrainProfile.random(
                        ThreadLocalRandom.current(),
                        request.centerX,
                        request.centerZ,
                        request.minRange,
                        request.maxRange);
        // Rejections happen before a chunk is ever requested. Everything below is a pure
        // noise-router query, so a dropped candidate costs no generation and no main-thread load;
        // that is what keeps one search inside its deadline on a world nobody has pre-generated.
        if (request.config.getBorderMargin() > 0
                && request.world.getWorldBorder().getDistanceToBorder(
                                candidate.x(), candidate.z())
                        < request.config.getBorderMargin()) return false;
        int surfaceY = Integer.MIN_VALUE;
        if (request.config.isBiomePrefilter() || request.config.isHeightPrefilter())
            surfaceY = RtpTerrainAnalyzer.estimatedSurfaceY(request.world, candidate.x(), candidate.z());
        // A generator that cannot answer for this position is never treated as a rejection: the
        // prefilter may only drop candidates the strict column analysis would also drop.
        if (request.config.isBiomePrefilter()
                && surfaceY != Integer.MIN_VALUE
                && RtpTerrainAnalyzer.bannedBiomeAt(
                        request.world,
                        candidate.x(),
                        surfaceY,
                        candidate.z(),
                        request.biomes)) return false;
        // An interior dimension has no sea level to compare against, so the height prefilter only
        // applies where the search walks down from open sky.
        if (request.config.isHeightPrefilter()
                && !request.interior
                && surfaceY != Integer.MIN_VALUE
                && surfaceY <= RtpTerrainAnalyzer.seaLevel(request.world)) return false;
        int chunkX = candidate.x() >> 4;
        int chunkZ = candidate.z() >> 4;
        for (Pending pending : request.pending)
            if (pending.chunkX == chunkX && pending.chunkZ == chunkZ) return false;
        for (Request other : active.values()) {
            if (other == request || other.world != request.world) continue;
            for (Pending pending : other.pending)
                if (pending.chunkX == chunkX && pending.chunkZ == chunkZ) return false;
        }
        ChunkAccess.addTicket(request.world, new ChunkPos(chunkX, chunkZ));
        request.pending.add(
                new Pending(
                        candidate,
                        chunkX,
                        chunkZ,
                        time + request.config.getChunkLoadTimeoutMillis(),
                        ChunkAccess.requestFull(request.world, chunkX, chunkZ),
                        true));
        return true;
    }

    /**
     * Analyses the column and teleports when it offers a safe stand. Runs synchronously, so the
     * decision and the teleport see the same world state and no stale snapshot can authorize it.
     */
    private static boolean teleportIfSafe(Request request, Pending pending, long time) {
        RtpTerrainProfile terrain =
                RtpTerrainAnalyzer.capture(
                        request.world,
                        pending.candidate.x(),
                        pending.candidate.z(),
                        request.interior,
                        request.floors,
                        request.biomes);
        if (terrain == null) return false;
        OptionalInt safeHeight = terrain.find();
        if (safeHeight.isEmpty()) return false;
        BlockPos destination =
                new BlockPos(pending.candidate.x(), safeHeight.getAsInt(), pending.candidate.z());
        if (!request.world.getWorldBorder().isWithinBounds(destination)) return false;
        request.player.setYRot(pending.candidate.yaw());
        request.player.setXRot(0);
        TeleportService.teleport(
                request.player,
                request.world,
                new Vec3(
                        destination.getX() + .5, destination.getY(), destination.getZ() + .5));
        // The landing spot is a single block on solid ground, so any distance the player had
        // already fallen must not be carried across the teleport as damage.
        request.player.resetFallDistance();
        finish(request, "success", true, time);
        drain(request);
        return true;
    }

    /** Drops the chunk ticket of a candidate that will not be used. */
    private static void discard(Request request, Pending pending) {
        if (!pending.ticket) return;
        pending.ticket = false;
        ChunkAccess.removeTicket(request.world, new ChunkPos(pending.chunkX, pending.chunkZ));
    }

    private static void releaseAll(Request request) {
        for (Pending pending : request.pending) discard(request, pending);
        request.pending.clear();
    }

    private static void finish(Request request, String key, boolean success, long time) {
        if (request.finished) return;
        request.finished = true;
        if (success && request.config.cooldownEnabled && request.config.cooldownSeconds > 0)
            cooldowns.put(
                    request.player.getUUID(), time + request.config.cooldownSeconds * 1000L);
        releaseAll(request);
        if (key != null) result(request.player, key);
    }

    private static void drain(Request request) {
        CompletableFuture<?>[] work =
                request.pending.stream()
                        .map(pending -> pending.loading)
                        .toArray(CompletableFuture[]::new);
        releaseAll(request);
        active.release(request.player.getUUID(), request, work);
    }

    public static void reset(boolean stopping) {
        for (Request request : new ArrayList<>(active.values())) {
            finish(request, "cancelled", false, now());
            drain(request);
        }
        cooldowns.clear();
        lastTick = 0;
        pauseUntil = 0;
        if (stopping) active.clear();
    }
}
