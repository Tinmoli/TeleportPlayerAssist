package tpa.compat;

import net.minecraft.commands.CommandSourceStack;

import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

/**
 * Structured command requirement that every generation can evaluate.
 *
 * <p>The command sources describe a guard as a combination of three facts instead of an opaque
 * lambda: whether it needs a player, which configuration switch enables it, and whether it needs
 * operator permission. Older generations collapse the facts back into a Brigadier predicate;
 * the Frontier generation maps the same facts to a 26.4 {@code PermissionProviderCheck} so the
 * server can filter the command tree and completions per player.
 */
public final class CommandGate {

    private final Predicate<CommandSourceStack> predicate;
    private final BooleanSupplier enabled;
    private final boolean playerOnly;
    private final boolean ownerOnly;

    private CommandGate(
            Predicate<CommandSourceStack> predicate,
            BooleanSupplier enabled,
            boolean playerOnly,
            boolean ownerOnly) {
        this.predicate = predicate;
        this.enabled = enabled;
        this.playerOnly = playerOnly;
        this.ownerOnly = ownerOnly;
    }

    /** Visible only to a source that has a player. */
    public static CommandGate player() {
        return new CommandGate(source -> source.getPlayer() != null, null, true, false);
    }

    /** Visible while {@code enabled} reports true. */
    public static CommandGate enabled(BooleanSupplier enabled) {
        return new CommandGate(source -> enabled.getAsBoolean(), enabled, false, false);
    }

    /** Visible to a player and while {@code enabled} reports true. */
    public static CommandGate playerEnabled(BooleanSupplier enabled) {
        return new CommandGate(
                source -> source.getPlayer() != null && enabled.getAsBoolean(), enabled, true, false);
    }

    /** Visible only to a source with operator (owner) permission. */
    public static CommandGate owner() {
        return new CommandGate(source -> Permissions.isOwner(source), null, false, true);
    }

    /** Combines this guard with another one; both must pass. */
    public CommandGate and(CommandGate other) {
        BooleanSupplier combinedEnabled;
        if (enabled == null) {
            combinedEnabled = other.enabled;
        } else if (other.enabled == null) {
            combinedEnabled = enabled;
        } else {
            combinedEnabled = () -> enabled.getAsBoolean() && other.enabled.getAsBoolean();
        }
        Predicate<CommandSourceStack> combinedPredicate =
                source -> predicate.test(source) && other.predicate.test(source);
        return new CommandGate(
                combinedPredicate,
                combinedEnabled,
                playerOnly || other.playerOnly,
                ownerOnly || other.ownerOnly);
    }

    /** Full predicate for generations where Brigadier evaluates a predicate on the source. */
    public boolean test(CommandSourceStack source) {
        return predicate.test(source);
    }

    /**
     * Tree visibility for older generations: only the configuration switch and operator permission
     * decide whether a source may see the command. "Player only" is checked when the command runs
     * (see {@link CommandNodes}), so the server console can list every command in help and still get
     * a clear message when it tries to run one that needs a player. Frontier's permission checks
     * receive only a {@code PermissionSet} and already follow this rule.
     */
    public boolean testTree(CommandSourceStack source) {
        if (!isEnabled()) {
            return false;
        }
        return !ownerOnly || Permissions.isOwner(source);
    }

    /** Whether the guard asks for a player source. */
    public boolean isPlayerOnly() {
        return playerOnly;
    }

    /** Whether the guard requires operator permission. */
    public boolean requiresOwner() {
        return ownerOnly;
    }

    /** Evaluates the configuration switch; true when the guard has no switch. */
    public boolean isEnabled() {
        return enabled == null || enabled.getAsBoolean();
    }
}
