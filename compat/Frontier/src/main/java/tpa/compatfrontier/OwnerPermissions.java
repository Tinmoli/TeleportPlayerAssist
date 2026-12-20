package tpa.compatfrontier;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.server.permissions.Permissions;
import tpa.compat.Permissions.Impl;

/**
 * 26.x permissions: operator level 2 corresponds to {@code COMMANDS_GAMEMASTER}; this matches
 * {@code hasPermission(2)} on the older generations. {@code COMMANDS_OWNER} would require level 4
 * and hide operator commands from ordinary OP level 2 players.
 */
public final class OwnerPermissions implements Impl {

    static final Permission OPERATOR_PERMISSION = Permissions.COMMANDS_GAMEMASTER;

    static boolean isOperator(PermissionSet permissions) {
        return permissions.hasPermission(OPERATOR_PERMISSION);
    }

    @Override
    public boolean isOwner(CommandSourceStack source) {
        return isOperator(source.permissions());
    }
}
