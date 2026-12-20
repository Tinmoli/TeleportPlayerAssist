package tpa.compat;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import tpa.language.LanguageManager;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Command tree builder that keeps the command sources valid across the 26.4 command-tree rewrite.
 *
 * <p>Up to the 26.3 line a node carries an arbitrary Brigadier {@code Predicate} as its
 * {@code requires} guard, and a custom suggestion provider is a plain {@code SuggestionProvider}.
 * From 26.4 the tree is copied into the suggestion and parse boxes, which only accept vanilla
 * permission checks as node requirements and only accept {@code CustomSuggestion} providers.
 * This builder keeps the {@code requires} and {@code suggests} style in the command sources:
 * each node collects structured {@link CommandGate}s, and the generation implementation turns them
 * into either a Brigadier predicate (older generations) or a real {@code PermissionProviderCheck}
 * (Frontier) so the 26.4 server filters the command tree and its completions per player. A node
 * with a guard is handled by Brigadier itself: it is not sent to, suggested to, or runnable by a
 * source the guard rejects.
 */
public final class CommandNodes {

    public interface Impl {

        /** Builds the node requirement for the given gates in this generation. */
        Predicate<CommandSourceStack> requirement(List<CommandGate> gates);

        /** Dynamic suggestion list for home names. */
        SuggestionProvider<CommandSourceStack> homeSuggestions();

        /** Dynamic suggestion list for warp names. */
        SuggestionProvider<CommandSourceStack> warpSuggestions();

        /** Dynamic suggestion list for pending teleport requests. */
        SuggestionProvider<CommandSourceStack> tpaSuggestions();
    }

    /** Base builder node; mirrors the fluent Brigadier builder methods used by the commands. */
    public abstract static class Node<N extends Node<N>> {

        final String name;
        final List<Node<?>> children = new ArrayList<>();
        final List<CommandGate> gates = new ArrayList<>();
        Command<CommandSourceStack> command;

        Node(String name) {
            this.name = name;
        }

        abstract N self();

        /** Restricts the node to sources matching {@code condition}; multiple guards all have to pass. */
        public N requires(CommandGate condition) {
            gates.add(condition);
            return self();
        }

        /** Runs {@code action} when the command reaches this node. */
        public N executes(Command<CommandSourceStack> action) {
            command = action;
            return self();
        }

        /** Adds a child node. */
        public N then(Node<?> child) {
            children.add(child);
            return self();
        }
    }

    public static final class Literal extends Node<Literal> {

        Literal(String name) {
            super(name);
        }

        @Override
        Literal self() {
            return this;
        }
    }

    public static final class Argument<T> extends Node<Argument<T>> {

        final ArgumentType<T> type;
        SuggestionProvider<CommandSourceStack> suggestions;

        Argument(String name, ArgumentType<T> type) {
            super(name);
            this.type = type;
        }

        @Override
        Argument<T> self() {
            return this;
        }

        /** Adds a custom suggestion provider. */
        public Argument<T> suggests(SuggestionProvider<CommandSourceStack> provider) {
            suggestions = provider;
            return this;
        }
    }

    private static Impl impl;

    public static void setImpl(Impl value) {
        impl = value;
    }

    private static Impl impl() {
        if (impl == null) {
            throw new IllegalStateException("CommandNodes compat not registered");
        }
        return impl;
    }

    public static Literal literal(String name) {
        return new Literal(name);
    }

    public static <T> Argument<T> argument(String name, ArgumentType<T> type) {
        return new Argument<>(name, type);
    }

    public static SuggestionProvider<CommandSourceStack> homeSuggestions() {
        return impl().homeSuggestions();
    }

    public static SuggestionProvider<CommandSourceStack> warpSuggestions() {
        return impl().warpSuggestions();
    }

    public static SuggestionProvider<CommandSourceStack> tpaSuggestions() {
        return impl().tpaSuggestions();
    }

    /** Registers a command tree built from {@link #literal} and {@link #argument}. */
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, Node<?> root) {
        if (!(root instanceof Literal literal)) {
            throw new IllegalArgumentException("A command root must be a literal node");
        }
        dispatcher.register(buildLiteral(literal, List.of()));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildLiteral(
            Literal literal, List<CommandGate> inherited) {
        List<CommandGate> gates = combine(inherited, literal.gates);
        LiteralArgumentBuilder<CommandSourceStack> builder = LiteralArgumentBuilder.literal(literal.name);
        apply(builder, literal, gates);
        for (Node<?> child : literal.children) {
            builder.then(build(child, gates));
        }
        return builder;
    }

    private static ArgumentBuilder<CommandSourceStack, ?> build(Node<?> node, List<CommandGate> inherited) {
        if (node instanceof Literal literal) {
            return buildLiteral(literal, inherited);
        }
        Argument<?> argument = (Argument<?>) node;
        List<CommandGate> gates = combine(inherited, argument.gates);
        RequiredArgumentBuilder<CommandSourceStack, ?> builder = argumentBuilder(argument, gates);
        for (Node<?> child : argument.children) {
            builder.then(build(child, gates));
        }
        return builder;
    }

    private static <T> RequiredArgumentBuilder<CommandSourceStack, T> argumentBuilder(
            Argument<T> node, List<CommandGate> gates) {
        RequiredArgumentBuilder<CommandSourceStack, T> builder =
                RequiredArgumentBuilder.argument(node.name, node.type);
        apply(builder, node, gates);
        if (node.suggestions != null) {
            builder.suggests(node.suggestions);
        }
        return builder;
    }

    private static void apply(
            ArgumentBuilder<CommandSourceStack, ?> builder, Node<?> node, List<CommandGate> gates) {
        if (!gates.isEmpty()) {
            builder.requires(impl().requirement(gates));
        }
        if (node.command != null) {
            builder.executes(guardPlayerOnly(node.command, gates));
        }
    }

    /**
     * Keeps player-only commands visible in the command tree (so the console's help lists every
     * command) while refusing to run them for sources without a player. The refusal is a localized
     * message instead of each handler's raw {@code getPlayerOrException()} error.
     */
    private static Command<CommandSourceStack> guardPlayerOnly(
            Command<CommandSourceStack> action, List<CommandGate> gates) {
        boolean playerOnly = false;
        for (CommandGate gate : gates) {
            if (gate.isPlayerOnly()) {
                playerOnly = true;
                break;
            }
        }
        if (!playerOnly) {
            return action;
        }
        return context -> {
            if (context.getSource().getPlayer() == null) {
                context.getSource().sendFailure(terminalPlayerOnlyMessage());
                return 0;
            }
            return action.run(context);
        };
    }

    /** Message shown when a console, RCON or command-block source runs a player-only command. */
    public static Component terminalPlayerOnlyMessage() {
        return LanguageManager.getTranslatedText(
                        "commands.teleport_commands.source.player_only", (ServerPlayer) null)
                .withStyle(ChatFormatting.RED);
    }

    private static List<CommandGate> combine(List<CommandGate> inherited, List<CommandGate> own) {
        if (own.isEmpty()) {
            return inherited;
        }
        if (inherited.isEmpty()) {
            return List.copyOf(own);
        }
        List<CommandGate> all = new ArrayList<>(inherited.size() + own.size());
        all.addAll(inherited);
        all.addAll(own);
        return List.copyOf(all);
    }
}
