package tpa.neoforge;

import com.mojang.authlib.GameProfile;

import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;

/** Tooltip hiding is still a marker component and profiles use a public constructor. */
final class GenerationDecoration implements StackDecoration {

    @Override
    public void hideTooltip(ItemStack stack) {
        stack.set(DataComponents.HIDE_TOOLTIP, Unit.INSTANCE);
    }

    @Override
    public void hideDefaultTooltip(ItemStack stack) {
        // 1.21.x has no per-section mask: HIDE_TOOLTIP self-clears the whole list, so the item
        // specific lines are dropped instead and the custom name plus lore stay readable.
        stack.set(DataComponents.HIDE_ADDITIONAL_TOOLTIP, Unit.INSTANCE);
    }

    @Override
    public void applyProfile(ItemStack stack, GameProfile profile) {
        stack.set(DataComponents.PROFILE, new ResolvableProfile(profile));
    }
}
