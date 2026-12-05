package tpa.forge;

import com.mojang.authlib.GameProfile;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.item.ItemStack;

/** 1.20.1 has no data components; decorations live in the item NBT. */
final class GenerationDecoration implements StackDecoration {

    private static final String HIDE_TOOLTIP = "HideFlags";
    private static final String SKULL_OWNER = "SkullOwner";

    @Override
    public void setName(ItemStack stack, Component name) {
        stack.setHoverName(name);
    }

    @Override
    public void addLore(ItemStack stack, Component line) {
        CompoundTag display = stack.getOrCreateTagElement("display");
        ListTag lore = display.getList("Lore", 8);
        lore.add(StringTag.valueOf(Component.Serializer.toJson(line)));
        display.put("Lore", lore);
    }

    @Override
    public void hideTooltip(ItemStack stack) {
        // 63 hides every vanilla tooltip section but keeps custom lore readable.
        stack.getOrCreateTag().putInt(HIDE_TOOLTIP, 63);
    }

    @Override
    public void hideDefaultTooltip(ItemStack stack) {
        // 1.20.1 exposes a single flag mask, so this is the same mask as hideTooltip: the vanilla
        // sections disappear while the custom name and lore stay readable.
        stack.getOrCreateTag().putInt(HIDE_TOOLTIP, 63);
    }

    @Override
    public void applyProfile(ItemStack stack, GameProfile profile) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.put(SKULL_OWNER, NbtUtils.writeGameProfile(new CompoundTag(), profile));
    }
}