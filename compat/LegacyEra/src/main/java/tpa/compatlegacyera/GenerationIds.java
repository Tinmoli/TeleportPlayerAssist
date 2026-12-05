package tpa.compatlegacyera;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;

import tpa.compat.Ids.Impl;

/** 1.20.1: identifiers are {@code ResourceLocation} and keys expose {@code location()}. */
public final class GenerationIds implements Impl {

    @Override
    public String blockId(Block block) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        return id == null ? "" : id.toString();
    }

    @Override
    public String itemId(Item item) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        return id == null ? "" : id.toString();
    }

    @Override
    public Item item(String id) {
        ResourceLocation parsed = ResourceLocation.tryParse(id);
        if (parsed == null) return null;
        return BuiltInRegistries.ITEM.get(parsed);
    }

    @Override
    public TagKey<Block> blockTag(String id) {
        ResourceLocation parsed = ResourceLocation.tryParse(id);
        return parsed == null ? null : TagKey.create(Registries.BLOCK, parsed);
    }

    @Override
    public TagKey<Biome> biomeTag(String id) {
        ResourceLocation parsed = ResourceLocation.tryParse(id);
        return parsed == null ? null : TagKey.create(Registries.BIOME, parsed);
    }

    @Override
    public String keyId(ResourceKey<?> key) {
        return key.location().toString();
    }
}
