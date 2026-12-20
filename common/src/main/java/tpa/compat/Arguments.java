package tpa.compat;

import com.mojang.brigadier.arguments.ArgumentType;

/**
 * Command argument types whose concrete classes changed in the 26.4 line.
 *
 * <p>Up to the 26.3 line, commands register plain Brigadier argument types such as
 * {@code StringArgumentType} and {@code BoolArgumentType}. From 26.4 the command tree is copied
 * into the suggestion and parse boxes, which only accepts arguments implementing
 * {@code SerializableArgument}; the vanilla replacements are {@code StringArgument} and
 * {@code BooleanArgument}. Reading a parsed value is unchanged: the wrappers still produce plain
 * strings and booleans, so callers keep using the Brigadier getters.
 */
public final class Arguments {

    public interface Impl {

        /** Boolean argument accepting {@code true} and {@code false}. */
        ArgumentType<Boolean> bool();

        /** Quoted string argument. */
        ArgumentType<String> string();

        /** Greedy string argument consuming the rest of the input. */
        ArgumentType<String> greedyString();
    }

    private static Impl impl;

    public static void setImpl(Impl value) {
        impl = value;
    }

    private static Impl impl() {
        if (impl == null) {
            throw new IllegalStateException("Arguments compat not registered");
        }
        return impl;
    }

    public static ArgumentType<Boolean> bool() {
        return impl().bool();
    }

    public static ArgumentType<String> string() {
        return impl().string();
    }

    public static ArgumentType<String> greedyString() {
        return impl().greedyString();
    }
}
