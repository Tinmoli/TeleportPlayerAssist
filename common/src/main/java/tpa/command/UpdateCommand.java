package tpa.command;

import tpa.compat.CommandGate;
import tpa.compat.CommandNodes;
import com.mojang.brigadier.CommandDispatcher;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

import tpa.TpaMod;
import tpa.config.ConfigManager;
import tpa.update.UpdateChecker;

/** {@code /tpaupdate}: forces an immediate update check; works in game and in the server console. */
public final class UpdateCommand {
    private UpdateCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        CommandNodes.register(dispatcher,
                CommandNodes.literal("tpaupdate")
                        .requires(
                                CommandGate.owner()
                                        .and(
                                                CommandGate.enabled(
                                                        () ->
                                                                ConfigManager.CONFIG != null
                                                                        && ConfigManager.CONFIG.update
                                                                                .isEnabled())))
                        .executes(
                                context -> {
                                    ServerPlayer player = context.getSource().getPlayer();
                                    return UpdateChecker.requestCheck(TpaMod.SERVER, player)
                                            ? 1
                                            : 0;
                                }));
    }
}
