package tpa.forge;

import com.mojang.authlib.GameProfile;

import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;

/** 1.21 - 1.21.1 have data components; tooltips use a marker and profiles a public constructor. */
final class GenerationDecoration implements StackDecoration {

    @Override
    public void setName(ItemStack stack, net.minecraft.network.chat.Component name) {
        stack.set(DataComponents.CUSTOM_NAME, name);
    }

    @Override
    public void addLore(ItemStack stack, net.minecraft.network.chat.Component line) {
        java.util.List<net.minecraft.network.chat.Component> lore = new java.util.ArrayList<>();
        var existing = stack.get(DataComponents.LORE);
        if (existing != null) lore.addAll(existing.lines());
        lore.add(line);
        stack.set(DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(lore));
    }

    @Override
    public void hideTooltip(ItemStack stack) {
        stack.set(DataComponents.HIDE_TOOLTIP, Unit.INSTANCE);
    }

    @Override
    public void hideDefaultTooltip(ItemStack stack) {
        // 1.21 - 1.21.1 have no per-section tooltip mask: HIDE_TOOLTIP self-clears the whole list,
        // so it cannot be reused here. HIDE_ADDITIONAL_TOOLTIP drops the item specific lines and
        // keeps the custom name plus lore, which is what a content slot needs.
        stack.set(DataComponents.HIDE_ADDITIONAL_TOOLTIP, Unit.INSTANCE);
    }

    @Override
    public void applyProfile(ItemStack stack, GameProfile profile) {
        stack.set(DataComponents.PROFILE, new ResolvableProfile(profile));
    }
}