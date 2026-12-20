package tpa.command;

import tpa.compat.CommandGate;
import tpa.compat.CommandNodes;

import com.mojang.brigadier.CommandDispatcher;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.DimensionArgument;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import tpa.Constants;
import tpa.config.ConfigManager;
import tpa.rtp.RtpManager;

public class RtpCommand {

    public static void register(CommandDispatcher<CommandSourceStack> commandDispatcher) {
        CommandNodes.register(commandDispatcher,
                CommandNodes.literal("rtp")
                        .requires(
                                CommandGate.playerEnabled(
                                        () ->
                                                ConfigManager.CONFIG != null
                                                        && ConfigManager.CONFIG.rtp.isEnabled()))
                        .executes(
                                context -> {
                                    final ServerPlayer player =
                                            context.getSource().getPlayerOrException();
                                    try {
                                        randomTeleport(player, (ServerLevel) player.level());
                                    } catch (Exception e) {
                                        Constants.LOGGER.error("Error in /rtp => ", e);
                                        return 0;
                                    }
                                    return 1;
                                })
                        .then(
                                CommandNodes.argument("dimension", DimensionArgument.dimension())
                                        .executes(
                                                context -> {
                                                    final ServerPlayer player =
                                                            context.getSource()
                                                                    .getPlayerOrException();
                                                    final ServerLevel dimension =
                                                            DimensionArgument.getDimension(
                                                                    context, "dimension");
                                                    try {
                                                        randomTeleport(player, dimension);
                                                    } catch (Exception e) {
                                                        Constants.LOGGER.error(
                                                                "Error in /rtp => ", e);
                                                        return 0;
                                                    }
                                                    return 1;
                                                })));
    }

    private static void randomTeleport(ServerPlayer player, ServerLevel targetWorld)
            throws Exception {
        RtpManager.request(player, targetWorld);
    }
}
