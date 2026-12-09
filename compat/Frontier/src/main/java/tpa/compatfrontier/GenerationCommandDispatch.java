package tpa.compatfrontier;

import net.minecraft.commands.Commands;
import tpa.compat.CommandDispatch.Impl;

/**
 * No-op on this generation.
 *
 * <p>The 26.4 {@code Commands} constructor no longer receives a ready dispatcher, so the mod
 * commands are appended from {@code tpa.mixin.CommandRegistrationMixin}, which runs right after the
 * vanilla commands were registered and still has the live dispatcher as a parameter.
 */
public final class GenerationCommandDispatch implements Impl {
   public void install(Commands commands) {
   }
}
