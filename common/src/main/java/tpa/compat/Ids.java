package tpa.compat;

import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;

/**
 * Resource identifiers and registry keys.
 *
 * <p>Minecraft renamed the id type and its accessors between generations:
 *
 * <ul>
 *   <li>1.20.1 - 1.21.1: {@code ResourceLocation}, {@code ResourceKey#location()}
 *   <li>1.21.11 - 26.3: {@code Identifier}, {@code ResourceKey#identifier()}
 * </ul>
 *
 * <p>Business code never names either type; it asks for the id string or the registry object it
 * needs, and the compat module supplies the generation-specific lookup.
 */
public final class Ids {

    public interface Impl {

        /** Registry id of a block, or an empty string when the block is not registered. */
        String blockId(Block block);

        /** Registry id of an item, or an empty string when the item is not registered. */
        String itemId(Item item);

        /** Item for a namespaced id, or {@code null} when the id is unknown or malformed. */
        Item item(String id);

        /** Block tag for a namespaced id, or {@code null} when the id is malformed. */
        TagKey<Block> blockTag(String id);

        /** Biome tag for a namespaced id, or {@code null} when the id is malformed. */
        TagKey<Biome> biomeTag(String id);

        /** String form of a registry key, for dimension and biome comparisons. */
        String keyId(ResourceKey<?> key);
    }

    private static Impl impl;

    public static void setImpl(Impl value) {
        impl = value;
    }

    private static Impl impl() {
        if (impl == null) {
            throw new IllegalStateException("Ids compat not registered");
        }
        return impl;
    }

    public static String blockId(Block block) {
        return impl().blockId(block);
    }

    public static String itemId(Item item) {
        return impl().itemId(item);
    }

    public static Item item(String id) {
        return impl().item(id);
    }

    public static TagKey<Block> blockTag(String id) {
        return impl().blockTag(id);
    }

    public static TagKey<Biome> biomeTag(String id) {
        return impl().biomeTag(id);
    }

    public static String keyId(ResourceKey<?> key) {
        return impl().keyId(key);
    }
}
