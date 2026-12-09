package tpa.mixin;

import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.Commands;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import tpa.compat.CommandDispatch;

/**
 * Registers the mod commands once the vanilla command tree exists.
 *
 * <p>How the dispatcher is reached differs per generation, so this injector only forwards the
 * fresh {@code Commands} instance to the compat hook; see {@link CommandDispatch}. Verified with
 * javap against every supported generation: {@code <init>} keeps the
 * {@code (CommandSelection, CommandBuildContext)} shape everywhere the mixin is applied.
 */
@Mixin(Commands.class)
public class CommandsMixin {

    @Inject(method = "<init>", at = @At("RETURN"))
    private void registerTeleportCommands(
            Commands.CommandSelection selection, CommandBuildContext context, CallbackInfo info) {
        CommandDispatch.install((Commands) (Object) this);
    }
}
