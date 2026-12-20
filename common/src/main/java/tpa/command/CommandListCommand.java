package tpa.command;

import tpa.compat.CommandNodes;
import tpa.compat.Permissions;
import static tpa.language.LanguageManager.getTranslatedText;
import static tpa.util.MessageService.sendPlayerMessage;

import com.mojang.brigadier.CommandDispatcher;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

import tpa.Constants;
import tpa.config.ConfigManager;

public class CommandListCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        // Usable from the server console too: the list is the mod's help page, so it must show
        // every enabled command and mark the ones that need a player in game.
        CommandNodes.register(dispatcher,
                CommandNodes.literal("tpals")
                        .executes(
                                context -> {
                                    CommandSourceStack source = context.getSource();
                                    ServerPlayer player = source.getPlayer();
                                    MutableComponent list =
                                            buildCommandList(source, player, player == null);
                                    if (player != null) {
                                        sendPlayerMessage(player, list, false);
                                    } else {
                                        source.sendSuccess(() -> list, false);
                                    }
                                    return 1;
                                }));
    }

    private static MutableComponent buildCommandList(
            CommandSourceStack source, ServerPlayer player, boolean console) {
        MutableComponent msg = Component.empty();

        // Header
        msg.append(
                        Component.literal("=== " + Constants.MOD_NAME + " v" + Constants.VERSION + " ")
                                .withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD))
                .append(
                        getTranslatedText("commands.teleport_commands.tpals.title", player)
                                .withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD))
                .append(
                        Component.literal(" ===")
                                .withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));

        // Every enabled command is listed; only player-only entries are tagged for the console.
        cmd(msg, "/tpals", "commands.teleport_commands.tpals.tpals", player, console, false);
        if (ConfigManager.CONFIG.spawn.isEnabled()) {
            cmd(msg, "/spawn", "commands.teleport_commands.tpals.spawn", player, console, true);
        }
        if (ConfigManager.CONFIG.back.isEnabled()) {
            cmd(msg, "/back", "commands.teleport_commands.tpals.back", player, console, true);
        }
        if (ConfigManager.CONFIG.home.isEnabled()) {
            cmd(
                    msg,
                    "/sethome <name>",
                    "commands.teleport_commands.tpals.sethome",
                    player,
                    console,
                    true);
            cmd(
                    msg,
                    "/home [name]",
                    "commands.teleport_commands.tpals.home",
                    player,
                    console,
                    true);
            cmd(
                    msg,
                    "/homes",
                    "commands.teleport_commands.tpals.homes",
                    player,
                    console,
                    true);
            cmd(
                    msg,
                    "/delhome <name>",
                    "commands.teleport_commands.tpals.delhome",
                    player,
                    console,
                    true);
            cmd(
                    msg,
                    "/renamehome <name> <new>",
                    "commands.teleport_commands.tpals.renamehome",
                    player,
                    console,
                    true);
            cmd(
                    msg,
                    "/defaulthome <name>",
                    "commands.teleport_commands.tpals.defaulthome",
                    player,
                    console,
                    true);
        }
        if (ConfigManager.CONFIG.warp.isEnabled()) {
            cmd(
                    msg,
                    "/warp <name>",
                    "commands.teleport_commands.tpals.warp",
                    player,
                    console,
                    true);
            cmd(
                    msg,
                    "/warps",
                    "commands.teleport_commands.tpals.warps",
                    player,
                    console,
                    true);
        }
        if (ConfigManager.CONFIG.tpa.isEnabled()) {
            cmd(
                    msg,
                    "/tpagui",
                    "commands.teleport_commands.tpals.tpagui",
                    player,
                    console,
                    true);
            cmd(
                    msg,
                    "/tpa <player>",
                    "commands.teleport_commands.tpals.tpa",
                    player,
                    console,
                    true);
            cmd(
                    msg,
                    "/tpahere <player>",
                    "commands.teleport_commands.tpals.tpahere",
                    player,
                    console,
                    true);
            cmd(
                    msg,
                    "/tpaaccept <player>",
                    "commands.teleport_commands.tpals.tpaaccept",
                    player,
                    console,
                    true);
            cmd(
                    msg,
                    "/tpadeny <player>",
                    "commands.teleport_commands.tpals.tpadeny",
                    player,
                    console,
                    true);
        }
        if (ConfigManager.CONFIG.rtp.isEnabled()) {
            cmd(
                    msg,
                    "/rtp [dimension]",
                    "commands.teleport_commands.tpals.rtp",
                    player,
                    console,
                    true);
        }
        if (Permissions.isOwner(source)) {
            if (ConfigManager.CONFIG.update.isEnabled()) {
                cmd(
                        msg,
                        "/tpaupdate",
                        "commands.teleport_commands.tpals.update",
                        player,
                        console,
                        false);
            }
            if (ConfigManager.CONFIG.warp.isEnabled()) {
                cmd(
                        msg,
                        "/setwarp <name>",
                        "commands.teleport_commands.tpals.setwarp",
                        player,
                        console,
                        true);
                cmd(
                        msg,
                        "/delwarp <name>",
                        "commands.teleport_commands.tpals.delwarp",
                        player,
                        console,
                        true);
                cmd(
                        msg,
                        "/renamewarp <name> <new>",
                        "commands.teleport_commands.tpals.renamewarp",
                        player,
                        console,
                        true);
            }
            cmd(
                    msg,
                    "/tpastorage json-to-sqlite",
                    "commands.teleport_commands.tpals.storage_json_to_sqlite",
                    player,
                    console,
                    false);
            cmd(
                    msg,
                    "/tpareload",
                    "commands.teleport_commands.tpals.reload",
                    player,
                    console,
                    false);
        }

        if (console) {
            msg.append("\n")
                    .append(
                            getTranslatedText(
                                            "commands.teleport_commands.tpals.console_hint",
                                            player)
                                    .withStyle(ChatFormatting.GRAY));
        }

        return msg;
    }

    private static void cmd(
            MutableComponent msg,
            String command,
            String descKey,
            ServerPlayer player,
            boolean console,
            boolean playersOnly) {
        msg.append("\n")
                .append(Component.literal("  " + command).withStyle(ChatFormatting.AQUA))
                .append(Component.literal(" - ").withStyle(ChatFormatting.DARK_GRAY))
                .append(getTranslatedText(descKey, player).withStyle(ChatFormatting.WHITE));
        if (console && playersOnly) {
            msg.append(
                    getTranslatedText(
                                    "commands.teleport_commands.tpals.players_only", player)
                            .withStyle(ChatFormatting.GRAY));
        }
    }
}
