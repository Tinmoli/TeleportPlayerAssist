package tpa.compatlegacyera;

import net.minecraft.commands.CommandSourceStack;

import tpa.compat.Permissions.Impl;

/** 1.20.1 permissions: {@code hasPermission(int)} on CommandSourceStack. */
public final class OwnerPermissions implements Impl {

    /** Vanilla operator permission level; the mod treats level 2 and above as owner. */
    private static final int OPERATOR_LEVEL = 2;

    @Override
    public boolean isOwner(CommandSourceStack source) {
        return source.hasPermission(OPERATOR_LEVEL);
    }
}
