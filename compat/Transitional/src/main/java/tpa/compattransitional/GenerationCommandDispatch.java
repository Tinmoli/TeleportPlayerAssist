package tpa.compattransitional;

import net.minecraft.commands.Commands;
import tpa.TpaMod;
import tpa.compat.CommandDispatch.Impl;

public final class GenerationCommandDispatch implements Impl {
   public void install(Commands commands) {
      TpaMod.registerCommands(commands.getDispatcher());
   }
}
