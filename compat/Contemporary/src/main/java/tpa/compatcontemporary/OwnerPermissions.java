package tpa.compatcontemporary;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.permissions.Permissions;
import tpa.compat.Permissions.Impl;

/**
 * 26.1-26.3 permissions: operator level 2 is {@code COMMANDS_GAMEMASTER}, matching the older
 * {@code hasPermission(2)} check of the LegacyEra and Transitional generations.
 */
public final class OwnerPermissions implements Impl {
    @Override
    public boolean isOwner(CommandSourceStack source) {
        return source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
    }
}
