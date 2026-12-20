package tpa.forge;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Menu base for 26.4 and later.
 *
 * <p>The slot list mirrors the one vanilla builds for a six-row chest menu: the fifty-four display
 * slots, then the twenty-seven player inventory slots, then the hotbar. The client applies slot
 * contents by index, so a shorter server-side list would push the display items into the wrong
 * slots. Coordinates are the vanilla six-row chest layout, which every supported generation shares.
 *
 * <p>A slot now carries a section, which tells the client which group the slot belongs to: the
 * container grid for the display slots, the inventory for the main rows and the hotbar for the
 * bottom row. The inventory and hotbar sections also make vanilla's own tab and highlight logic
 * treat these slots as ordinary player slots.
 */
abstract class GenerationMenu extends AbstractContainerMenu {

    /** Display slots; a six-row chest grid. */
    static final int DISPLAY_SLOTS = 54;
    private static final int COLUMNS = 9;
    private static final int SLOT_SIZE = 18;
    private static final int GRID_X = 8;
    private static final int GRID_Y = 18;
    /** First row of the player inventory below a six-row grid. */
    private static final int INVENTORY_Y = 139;
    private static final int INVENTORY_ROWS = 3;
    private static final int HOTBAR_Y = 197;

    GenerationMenu(int containerId, Inventory inventory, SimpleContainer container) {
        super(MenuType.GENERIC_9x6, containerId);
        for (int slot = 0; slot < DISPLAY_SLOTS; slot++) {
            addSlot(new DisplaySlot(
                    container,
                    slot,
                    GRID_X + (slot % COLUMNS) * SLOT_SIZE,
                    GRID_Y + (slot / COLUMNS) * SLOT_SIZE,
                    Slot.Section.CONTAINER));
        }
        for (int row = 0; row < INVENTORY_ROWS; row++) {
            for (int column = 0; column < COLUMNS; column++) {
                // Inventory stores the hotbar first, so the main rows start nine entries in.
                addSlot(new Slot(
                        inventory,
                        column + row * COLUMNS + COLUMNS,
                        GRID_X + column * SLOT_SIZE,
                        INVENTORY_Y + row * SLOT_SIZE,
                        Slot.Section.INVENTORY));
            }
        }
        for (int column = 0; column < COLUMNS; column++) {
            addSlot(new Slot(inventory, column, GRID_X + column * SLOT_SIZE, HOTBAR_Y, Slot.Section.HOTBAR));
        }
    }

    /**
     * Receives a click in platform-neutral form.
     *
     * <p>{@code quickMove} is true for shift-clicks: vanilla reports those as {@code QUICK_MOVE}
     * while the button index stays the same, so the flag has to travel separately.
     */
    abstract void onClickSlot(int slotId, int button, boolean quickMove);

    @Override
    public void clicked(int slotId, int button, ContainerInput input, Player who) {
        if (slotId < 0 || slotId >= DISPLAY_SLOTS) {
            // Outside clicks and the player inventory keep vanilla behaviour.
            super.clicked(slotId, button, input, who);
            return;
        }
        // The display grid is read-only, so only a plain click and a shift-click mean anything
        // here. Swap, throw, clone, quick-craft and pickup-all would all reach the button mapper
        // as a plain left click, so they are dropped before the callback sees them.
        if (input != ContainerInput.PICKUP && input != ContainerInput.QUICK_MOVE) return;
        onClickSlot(slotId, button, input == ContainerInput.QUICK_MOVE);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        // Shift-click must never move items into the read-only display slots.
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        // The menu is closed explicitly; a distance or liveness check would close it mid-click.
        return true;
    }

    /** Display grid slot: shows an item but never accepts or yields one. */
    private static final class DisplaySlot extends Slot {

        private DisplaySlot(Container container, int slot, int x, int y, Slot.Section section) {
            super(container, slot, x, y, section);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player who) {
            return false;
        }
    }
}
