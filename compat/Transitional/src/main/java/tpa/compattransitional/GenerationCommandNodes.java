package tpa.compattransitional;

import com.mojang.brigadier.suggestion.SuggestionProvider;

import net.minecraft.commands.CommandSourceStack;

import tpa.compat.CommandGate;
import tpa.compat.CommandNodes;
import tpa.suggestion.HomeSuggestionProvider;
import tpa.suggestion.TpaSuggestionProvider;
import tpa.suggestion.WarpSuggestionProvider;

import java.util.List;
import java.util.function.Predicate;

public final class GenerationCommandNodes implements CommandNodes.Impl {

    @Override
    public Predicate<CommandSourceStack> requirement(List<CommandGate> gates) {
        return source -> {
            for (CommandGate gate : gates) {
                if (!gate.testTree(source)) {
                    return false;
                }
            }
            return true;
        };
    }

    @Override
    public SuggestionProvider<CommandSourceStack> homeSuggestions() {
        return new HomeSuggestionProvider();
    }

    @Override
    public SuggestionProvider<CommandSourceStack> warpSuggestions() {
        return new WarpSuggestionProvider();
    }

    @Override
    public SuggestionProvider<CommandSourceStack> tpaSuggestions() {
        return new TpaSuggestionProvider();
    }
}
