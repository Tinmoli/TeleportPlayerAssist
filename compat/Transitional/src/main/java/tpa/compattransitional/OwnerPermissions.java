package tpa.compattransitional;

import net.minecraft.commands.CommandSourceStack;

import tpa.compat.Permissions.Impl;

/** 1.21 - 1.21.11 permissions: hasPermission(int) still exists on CommandSourceStack. */
public final class OwnerPermissions implements Impl {

    private static final int OPERATOR_LEVEL = 2;

    @Override
    public boolean isOwner(CommandSourceStack source) {
        return source.hasPermission(OPERATOR_LEVEL);
    }
}
