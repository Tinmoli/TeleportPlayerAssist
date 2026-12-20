package tpa;

import tpa.gui.SkinService;

import tpa.compat.Ids;
import com.mojang.brigadier.CommandDispatcher;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import tpa.command.BackCommand;
import tpa.command.CommandListCommand;
import tpa.command.HomeCommand;
import tpa.command.ReloadCommand;
import tpa.command.RtpCommand;
import tpa.command.SpawnCommand;
import tpa.command.StorageConvertCommand;
import tpa.command.TpaCommand;
import tpa.command.UpdateCommand;
import tpa.command.WarpCommand;
import tpa.config.ConfigManager;
import tpa.language.LanguageManager;
import tpa.rtp.RtpManager;
import tpa.storage.StorageManager;
import tpa.teleport.DeathLocationStorage;
import tpa.teleport.TeleportDelayManager;
import tpa.update.UpdateChecker;

import java.nio.file.Path;
import java.nio.file.Paths;

public class TpaMod {
    public static String MOD_LOADER;
    public static Path CONFIG_DIR;
    public static Path LANG_DIR;
    public static MinecraftServer SERVER;

    private static boolean initialized;

    /**
     * Initializes once per server instance; safe to call from several mixin entry points.
     *
     * @return {@code true} when this call performed the initialization
     */
    public static synchronized boolean ensureInitialized(MinecraftServer server) {
        if (initialized && SERVER == server) return false;
        initializeMod(server);
        return true;
    }

    /** Initializes configuration, storage and runtime services for this server. */
    public static synchronized void initializeMod(MinecraftServer server) {
        initialized = true;
        RtpManager.reset(true);
        Constants.LOGGER.info("Initializing tpa (V{})! Hello {}!", Constants.VERSION, MOD_LOADER);

        // Static state survives integrated-server restarts in the same JVM.
        // Cancel old timers and requests before binding to the new server.
        TeleportDelayManager.cancelAll();
        TpaCommand.clearRequests();

        // DATA_NAMESPACE (not MOD_ID): existing worlds keep their data after the loader-id rename.
        CONFIG_DIR =
                Paths.get(System.getProperty("user.dir"))
                        .resolve("config")
                        .resolve(Constants.DATA_NAMESPACE);
        LANG_DIR = CONFIG_DIR.resolve("lang");
        SERVER = server;

        ConfigManager.initialize();
        SkinService.initialize();
        StorageManager.initialize();
        DeathLocationStorage.loadFromDatabase();

        // Synchronize managed built-in language files on every startup.
        LanguageManager.syncBuiltinLangFiles();
        UpdateChecker.reset();
    }

    /** Clears the guard so an integrated server restart re-initializes in the same JVM. */
    public static synchronized void resetInitialization() {
        initialized = false;
    }

    /**
     * Reloads all mutable runtime state from disk. Pending teleports and TPA requests are cancelled
     * first so callbacks created with old settings or player references cannot run after the
     * reload.
     */
    public static synchronized void reloadRuntimeState() throws Exception {
        RtpManager.reset(false);
        if (CONFIG_DIR == null || LANG_DIR == null || SERVER == null) {
            throw new IllegalStateException("TPA has not finished initializing.");
        }

        TeleportDelayManager.cancelAll();
        TpaCommand.clearRequests();
        ConfigManager.load();
        StorageManager.reloadFromSqlite();
        DeathLocationStorage.loadFromDatabase();
        LanguageManager.syncBuiltinLangFiles();

        // Refresh each connected client's command tree because enabled flags are
        // evaluated by command requirements and may have changed.
        for (ServerPlayer player : SERVER.getPlayerList().getPlayers()) {
            SERVER.getCommands().sendCommands(player);
        }

        UpdateChecker.resetForReload();
        Constants.LOGGER.info("Reloaded TPA configuration, SQLite storage, and language files.");
    }

    /** Registers the command handlers; their requirements honor the current configuration. */
    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        BackCommand.register(dispatcher);
        HomeCommand.register(dispatcher);
        TpaCommand.register(dispatcher);
        WarpCommand.register(dispatcher);
        SpawnCommand.register(dispatcher);
        CommandListCommand.register(dispatcher);
        RtpCommand.register(dispatcher);
        StorageConvertCommand.register(dispatcher);
        ReloadCommand.register(dispatcher);
        UpdateCommand.register(dispatcher);
    }

    // Runs when the playerDeath mixin calls it, updates the /back command position
    public static void onPlayerDeath(ServerPlayer player) {
        BlockPos pos = new BlockPos(player.getBlockX(), player.getBlockY(), player.getBlockZ());
        String world = Ids.keyId(player.level().dimension());
        String uuid = player.getStringUUID();

        DeathLocationStorage.setDeathLocation(uuid, pos, world);
    }
}