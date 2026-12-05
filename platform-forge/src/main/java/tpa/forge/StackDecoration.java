package tpa.forge;

import com.mojang.authlib.GameProfile;

import net.minecraft.world.item.ItemStack;

/**
 * Item-stack decoration whose API differs between generations.
 *
 * <p>1.20.1 has no data components at all and decorates through item NBT; 1.21+ uses
 * {@code DataComponents}, and 26.x changed the tooltip component again. One implementation ships
 * per generation.
 */
interface StackDecoration {

    /** Sets the display name. */
    void setName(net.minecraft.world.item.ItemStack stack, net.minecraft.network.chat.Component name);

    /** Appends a lore line. */
    void addLore(net.minecraft.world.item.ItemStack stack, net.minecraft.network.chat.Component line);

    /** Suppresses the whole tooltip on this stack, custom name and lore included. */
    void hideTooltip(ItemStack stack);

    /** Hides only the vanilla tooltip sections, leaving the custom name and lore readable. */
    void hideDefaultTooltip(ItemStack stack);

    /** Applies a player skin to this stack. */
    void applyProfile(ItemStack stack, GameProfile profile);
}