package tpa.command;

import tpa.compat.Permissions;
import com.mojang.brigadier.CommandDispatcher;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import tpa.TpaMod;
import tpa.update.UpdateChecker;

/** {@code /tpaupdate}: forces an immediate update check. */
public final class UpdateCommand {
    private UpdateCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("tpaupdate")
                        .requires(source -> Permissions.isOwner(source))
                        .executes(
                                context -> {
                                    ServerPlayer player = context.getSource().getPlayer();
                                    boolean accepted =
                                            UpdateChecker.requestCheck(TpaMod.SERVER, player);
                                    if (accepted && player == null) {
                                        context.getSource()
                                                .sendSuccess(
                                                        () ->
                                                                Component.literal(
                                                                        "Update check requested; the result is logged and shown to online players."),
                                                        false);
                                    }
                                    return accepted ? 1 : 0;
                                }));
    }
}
