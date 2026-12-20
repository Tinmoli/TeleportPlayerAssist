package tpa.forge;

import com.mojang.authlib.GameProfile;

import java.util.LinkedHashSet;
import java.util.SequencedSet;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.item.component.TooltipDisplay;

/** 26.4 line: the tooltip display gained a split-lines flag ahead of hide-tooltip and hidden components. */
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
        stack.set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, true, new LinkedHashSet<>()));
    }

    @Override
    public void hideDefaultTooltip(ItemStack stack) {
        // hideTooltip must stay false here: a true value makes ItemStack.getTooltipLines return an
        // empty list before the custom name and lore are appended. Listing the vanilla sections in
        // hiddenComponents suppresses them one by one and leaves the custom lines readable.
        stack.set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, false, vanillaSections()));
    }

    private static SequencedSet<DataComponentType<?>> vanillaSections() {
        SequencedSet<DataComponentType<?>> hidden = new LinkedHashSet<>();
        hidden.add(DataComponents.ATTRIBUTE_MODIFIERS);
        hidden.add(DataComponents.ENCHANTMENTS);
        hidden.add(DataComponents.STORED_ENCHANTMENTS);
        hidden.add(DataComponents.UNBREAKABLE);
        hidden.add(DataComponents.REPAIR_COST);
        hidden.add(DataComponents.DAMAGE);
        hidden.add(DataComponents.CAN_PLACE_ON);
        hidden.add(DataComponents.CAN_BREAK);
        return hidden;
    }

    @Override
    public void applyProfile(ItemStack stack, GameProfile profile) {
        stack.set(DataComponents.PROFILE, ResolvableProfile.createResolved(profile));
    }
}
