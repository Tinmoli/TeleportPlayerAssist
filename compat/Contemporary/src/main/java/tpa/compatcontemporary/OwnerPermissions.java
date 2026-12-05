package tpa.compatcontemporary;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.permissions.Permissions;
import tpa.compat.Permissions.Impl;

public final class OwnerPermissions implements Impl {
   public boolean isOwner(CommandSourceStack source) {
      return source.permissions().hasPermission(Permissions.COMMANDS_OWNER);
   }
}
