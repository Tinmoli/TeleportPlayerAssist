package tpa.suggestion;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;

import net.minecraft.commands.CommandSourceStack;

import tpa.Constants;
import tpa.storage.NamedLocation;
import tpa.storage.StorageManager;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public class WarpSuggestionProvider implements SuggestionProvider<CommandSourceStack> {
    @Override
    public CompletableFuture<Suggestions> getSuggestions(
            CommandContext<CommandSourceStack> context, SuggestionsBuilder builder) {
        try {
            List<NamedLocation> warps = StorageManager.STORAGE.getWarps();

            for (NamedLocation warp : warps) {
                builder.suggest(warp.getName());
            }

            return builder.buildFuture();
        } catch (Exception e) {
            Constants.LOGGER.error("Error getting warp suggestions! ", e);
            // Brigadier expects a future; returning null would NPE in the completion pipeline.
            return builder.buildFuture();
        }
    }
}
