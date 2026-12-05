package tpa.neoforge;

import java.util.LinkedHashSet;
import java.util.SequencedSet;

import com.mojang.authlib.GameProfile;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.item.component.TooltipDisplay;

/** Tooltips are toggled through TOOLTIP_DISPLAY and profiles are created resolved. */
final class GenerationDecoration implements StackDecoration {

    @Override
    public void hideTooltip(ItemStack stack) {
        stack.set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, new LinkedHashSet<>()));
    }

    @Override
    public void hideDefaultTooltip(ItemStack stack) {
        // A true hideTooltip flag makes ItemStack.getTooltipLines return early, dropping the custom
        // name and lore with it. Hiding the vanilla sections individually keeps those lines visible.
        stack.set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(false, vanillaSections()));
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
