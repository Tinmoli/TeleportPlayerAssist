package tpa.compatcontemporary;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import tpa.compat.Ids.Impl;

public final class GenerationIds implements Impl {
   public String blockId(Block block) {
      Identifier id = BuiltInRegistries.BLOCK.getKey(block);
      return id == null ? "" : id.toString();
   }

   public String itemId(Item item) {
      Identifier id = BuiltInRegistries.ITEM.getKey(item);
      return id == null ? "" : id.toString();
   }

   public Item item(String id) {
      Identifier parsed = Identifier.tryParse(id);
      return parsed == null ? null : (Item)BuiltInRegistries.ITEM.getValue(parsed);
   }

   public TagKey<Block> blockTag(String id) {
      Identifier parsed = Identifier.tryParse(id);
      return parsed == null ? null : TagKey.create(Registries.BLOCK, parsed);
   }

   public TagKey<Biome> biomeTag(String id) {
      Identifier parsed = Identifier.tryParse(id);
      return parsed == null ? null : TagKey.create(Registries.BIOME, parsed);
   }

   public String keyId(ResourceKey<?> key) {
      return key.identifier().toString();
   }
}
