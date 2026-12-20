package tpa.compatcontemporary;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import tpa.compat.Arguments.Impl;

public final class GenerationArguments implements Impl {

    @Override
    public ArgumentType<Boolean> bool() {
        return BoolArgumentType.bool();
    }

    @Override
    public ArgumentType<String> string() {
        return StringArgumentType.string();
    }

    @Override
    public ArgumentType<String> greedyString() {
        return StringArgumentType.greedyString();
    }
}
