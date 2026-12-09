package tpa.mixin;

import com.mojang.brigadier.CommandDispatcher;

import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import tpa.TpaMod;

/**
 * Registers the mod commands on the generation whose {@code Commands} no longer exposes its tree.
 *
 * <p>{@code Commands#registerVanillaCommands} is the only place that still receives the live
 * dispatcher: {@code createVanilla} builds one and passes it straight in. Appending at its RETURN
 * runs after every vanilla command and before the suggestion and parse boxes are derived from the
 * tree, so the new commands are visible to clients.
 *
 * <p>Upstream sensitive: the target descriptor is
 * {@code (Lcom/mojang/brigadier/CommandDispatcher;Lnet/minecraft/commands/Commands$CommandSelection;Lnet/minecraft/commands/CommandBuildContext;)V}.
 * On an upgrade, confirm with {@code javap -p -classpath <mapped server jar> net.minecraft.commands.Commands}
 * that the method is still static and still takes the dispatcher first; the mixin config lists it
 * with a lowered require so a rename degrades to a logged warning instead of a failed launch.
 */
@Mixin(Commands.class)
public class CommandRegistrationMixin {

    @Inject(method = "registerVanillaCommands", at = @At("RETURN"))
    private static void registerTeleportCommands(
            CommandDispatcher<CommandSourceStack> dispatcher,
            Commands.CommandSelection selection,
            CommandBuildContext context,
            CallbackInfo info) {
        TpaMod.registerCommands(dispatcher);
    }
}
