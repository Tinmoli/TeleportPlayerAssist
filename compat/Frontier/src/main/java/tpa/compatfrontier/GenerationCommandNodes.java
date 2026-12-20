package tpa.compatfrontier;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.serialization.MapCodec;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.suggestions.ServerOnlyCustomSuggestion;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionSet;

import tpa.Constants;
import tpa.command.TpaCommand;
import tpa.compat.CommandGate;
import tpa.compat.CommandNodes;
import tpa.storage.NamedLocation;
import tpa.storage.PlayerData;
import tpa.storage.StorageManager;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;

/**
 * 26.4 command-tree support: structured node guards become real permission checks so the server
 * filters commands and completions per player, and custom suggestions are server-computed
 * {@code ServerOnlyCustomSuggestion}s (the client receives an {@code AskServer} marker and asks
 * the server to evaluate the provider against its {@code SuggestionContext}).
 */
public final class GenerationCommandNodes implements CommandNodes.Impl {

    @Override
    public Predicate<CommandSourceStack> requirement(List<CommandGate> gates) {
        return Commands.<CommandSourceStack>hasPermission(new GateCheck(List.copyOf(gates)));
    }

    @Override
    public SuggestionProvider<CommandSourceStack> homeSuggestions() {
        return new HomeSuggestions().toBrigadier();
    }

    @Override
    public SuggestionProvider<CommandSourceStack> warpSuggestions() {
        return new WarpSuggestions().toBrigadier();
    }

    @Override
    public SuggestionProvider<CommandSourceStack> tpaSuggestions() {
        return new TpaSuggestions().toBrigadier();
    }

    /**
     * Permission check carrying every structured gate of a node. Configuration switches are global,
     * so they are evaluated live inside {@link #check(PermissionSet)}; the owner gate asks for the
     * operator permission level exactly like {@link OwnerPermissions#isOwner(CommandSourceStack)}.
     */
    private static final class GateCheck implements PermissionCheck {

        private final List<CommandGate> gates;

        GateCheck(List<CommandGate> gates) {
            this.gates = gates;
        }

        @Override
        public boolean check(PermissionSet source) {
            for (CommandGate gate : gates) {
                if (!gate.isEnabled()) {
                    return false;
                }
                if (gate.requiresOwner() && !OwnerPermissions.isOperator(source)) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public MapCodec<? extends PermissionCheck> codec() {
            return MapCodec.unit(this);
        }
    }

    private static final class HomeSuggestions implements ServerOnlyCustomSuggestion {

        @Override
        public CompletableFuture<Suggestions> generate(
                MinecraftServer server,
                CommandContext<? extends SuggestionContext> context,
                SuggestionsBuilder builder) {
            try {
                if (context.getSource().entity() instanceof ServerPlayer player) {
                    Optional<PlayerData> optionalPlayerStorage =
                            StorageManager.STORAGE.getPlayer(player.getStringUUID());
                    if (optionalPlayerStorage.isPresent()) {
                        for (NamedLocation home : optionalPlayerStorage.get().getHomes()) {
                            builder.suggest(home.getName());
                        }
                    }
                }
            } catch (Exception e) {
                Constants.LOGGER.error("Error getting home suggestions! ", e);
            }
            return builder.buildFuture();
        }
    }

    private static final class WarpSuggestions implements ServerOnlyCustomSuggestion {

        @Override
        public CompletableFuture<Suggestions> generate(
                MinecraftServer server,
                CommandContext<? extends SuggestionContext> context,
                SuggestionsBuilder builder) {
            try {
                List<NamedLocation> warps = StorageManager.STORAGE.getWarps();
                for (NamedLocation warp : warps) {
                    builder.suggest(warp.getName());
                }
            } catch (Exception e) {
                Constants.LOGGER.error("Error getting warp suggestions! ", e);
            }
            return builder.buildFuture();
        }
    }

    private static final class TpaSuggestions implements ServerOnlyCustomSuggestion {

        @Override
        public CompletableFuture<Suggestions> generate(
                MinecraftServer server,
                CommandContext<? extends SuggestionContext> context,
                SuggestionsBuilder builder) {
            try {
                if (context.getSource().entity() instanceof ServerPlayer player) {
                    String playerUUID = player.getStringUUID();
                    TpaCommand.getAllRequests().stream()
                            .filter(r -> r.targetUUID.equals(playerUUID))
                            .forEach(
                                    r -> {
                                        ServerPlayer initiator =
                                                server.getPlayerList()
                                                        .getPlayer(UUID.fromString(r.initiatorUUID));
                                        if (initiator != null) {
                                            builder.suggest(initiator.getName().getString());
                                        }
                                    });
                }
            } catch (Exception e) {
                Constants.LOGGER.error("Error getting tpa suggestions! ", e);
            }
            return builder.buildFuture();
        }
    }
}
