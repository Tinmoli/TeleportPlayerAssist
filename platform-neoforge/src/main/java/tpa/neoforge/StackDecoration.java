package tpa.neoforge;

import com.mojang.authlib.GameProfile;

import net.minecraft.world.item.ItemStack;

/**
 * Item-stack decoration whose API differs between generations.
 *
 * <p>Tooltip hiding and player-head profiles both moved: 1.21.x uses {@code DataComponents.HIDE_TOOLTIP}
 * and {@code ResolvableProfile.createResolved}, 26.x replaced them with {@code TOOLTIP_DISPLAY} and the
 * same {@code PROFILE} component but different helpers. One implementation ships per generation.
 */
interface StackDecoration {

    /** Suppresses the whole tooltip on this stack, custom name and lore included. */
    void hideTooltip(ItemStack stack);

    /** Hides only the vanilla tooltip sections, leaving the custom name and lore readable. */
    void hideDefaultTooltip(ItemStack stack);

    /** Applies a player skin to this stack. */
    void applyProfile(ItemStack stack, GameProfile profile);
}
