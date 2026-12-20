package tpa.compatfrontier;

import com.mojang.brigadier.arguments.ArgumentType;
import net.minecraft.commands.arguments.BooleanArgument;
import net.minecraft.commands.arguments.StringArgument;
import tpa.compat.Arguments.Impl;

public final class GenerationArguments implements Impl {

    @Override
    public ArgumentType<Boolean> bool() {
        return BooleanArgument.bool();
    }

    @Override
    public ArgumentType<String> string() {
        return StringArgument.string();
    }

    @Override
    public ArgumentType<String> greedyString() {
        return StringArgument.greedyString();
    }
}
