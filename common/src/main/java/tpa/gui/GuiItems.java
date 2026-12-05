package tpa.gui;

import net.minecraft.world.item.Item;

import tpa.compat.Ids;

final class GuiItems {
    private static final String BACKGROUND = "minecraft:gray_stained_glass_pane";

    private GuiItems() {}

    static Item background() {
        return Ids.item(BACKGROUND);
    }
}
