package tpa.compat;

import net.minecraft.commands.CommandSourceStack;

/** Owner-level permission check; each MC generation supplies the predicate that matches its API. */
public final class Permissions {

    /** Returns {@code true} when the source has owner (console-equivalent) permissions. */
    public interface Impl {
        boolean isOwner(CommandSourceStack source);
    }

    private static Impl impl;

    /** Called once by the platform entrypoint before any command or GUI runs. */
    public static void setImpl(Impl value) {
        impl = value;
    }

    public static boolean isOwner(CommandSourceStack source) {
        if (impl == null) {
            throw new IllegalStateException("Permissions compat not registered");
        }
        return impl.isOwner(source);
    }
}
