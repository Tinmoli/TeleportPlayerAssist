package tpa.compat;

import net.minecraft.commands.Commands;

/**
 * Hands the freshly built command tree to the mod.
 *
 * <p>The vanilla {@code Commands} object stopped holding its dispatcher: up to the 26.3 line a
 * {@code getDispatcher()} accessor existed, and the 26.4 line keeps the tree only inside its
 * suggestion and parse boxes. Each compat generation therefore decides how to reach the dispatcher;
 * the shared mixin always calls this hook.
 */
public final class CommandDispatch {

    public interface Impl {

        /** Registers the mod commands into the tree that {@code commands} was built with. */
        void install(Commands commands);
    }

    private static Impl impl;

    public static void setImpl(Impl value) {
        impl = value;
    }

    private static Impl impl() {
        if (impl == null) {
            throw new IllegalStateException("CommandDispatch compat not registered");
        }
        return impl;
    }

    public static void install(Commands commands) {
        impl().install(commands);
    }
}
