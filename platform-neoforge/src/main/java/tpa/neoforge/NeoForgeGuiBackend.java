package tpa.neoforge;

import tpa.gui.ClickType;
import com.mojang.authlib.GameProfile;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.MenuConstructor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import tpa.gui.ClickCallback;
import tpa.gui.GuiBackend;

/**
 * Vanilla container-menu GUI. SGUI supports Fabric only, so this platform drives a plain
 * {@link net.minecraft.world.inventory.AbstractContainerMenu} instead: the display slots never
 * accept items and clicks are routed back to the mod through the menu callback.
 *
 * <p>The slot contents live in a {@link SimpleContainer} owned by {@link NeoGui}, and a fresh menu
 * instance is created for every open. That split matters: the menu id is fixed when the menu is
 * constructed, so reusing one instance would report a stale id and the client would apply the slot
 * contents to whatever menu it had bound to that id.
 */
public final class NeoForgeGuiBackend implements GuiBackend {

    /** Generation-specific stack decoration; one implementation ships per generation. */
    private static final StackDecoration DECORATION = new GenerationDecoration();

    @Override
    public Element element(Item item) {
        return new NeoElement(new ItemStack(item));
    }

    @Override
    public Gui create(ServerPlayer player, GuiBackend.Type type, Component title) {
        return new NeoGui(player, title);
    }

    private static final class NeoElement implements Element {
        private final ItemStack stack;

        private NeoElement(ItemStack stack) {
            this.stack = stack;
        }

        @Override
        public Element setName(Component name) {
            stack.set(DataComponents.CUSTOM_NAME, name);
            return this;
        }

        @Override
        public Element addLoreLine(Component line) {
            List<Component> lore = new ArrayList<>();
            var existing = stack.get(DataComponents.LORE);
            if (existing != null) {
                lore.addAll(existing.lines());
            }
            lore.add(line);
            stack.set(DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(lore));
            return this;
        }

        @Override
        public Element hideTooltip() {
            DECORATION.hideTooltip(stack);
            return this;
        }

        @Override
        public Element hideDefaultTooltip() {
            // Content slots keep their custom name and lore; only the vanilla sections go away.
            DECORATION.hideDefaultTooltip(stack);
            return this;
        }

        @Override
        public Element setProfile(GameProfile profile) {
            if (profile != null) {
                DECORATION.applyProfile(stack, profile);
            }
            return this;
        }

        @Override
        public Element setCallback(ClickCallback callback) {
            // Stored on the gui side; a lone element has nothing to bind to yet.
            this.callback = callback;
            return this;
        }

        private ClickCallback callback;

        @Override
        public Element build() {
            return this;
        }
    }

    /** Display slots plus callbacks; survives across opens, unlike the menu instance. */
    static final class NeoGui implements Gui {

        private final ServerPlayer player;
        private final SimpleContainer container = new SimpleContainer(GenerationMenu.DISPLAY_SLOTS);
        private final List<Element> elements = new ArrayList<>();
        private Component title;

        NeoGui(ServerPlayer player, Component title) {
            this.player = player;
            this.title = title;
            for (int slot = 0; slot < GenerationMenu.DISPLAY_SLOTS; slot++) {
                elements.add(null);
            }
        }

        @Override
        public int getSize() {
            return GenerationMenu.DISPLAY_SLOTS;
        }

        @Override
        public void setTitle(Component title) {
            // Vanilla sends the screen title once, inside the open packet, so a rename only shows
            // on the next open. Reopening from inside a click would drop the player out of the
            // menu mid-interaction, which is worse than a stale heading.
            this.title = title;
        }

        @Override
        public void clearSlot(int index) {
            if (index < 0 || index >= GenerationMenu.DISPLAY_SLOTS) {
                return;
            }
            container.setItem(index, ItemStack.EMPTY);
            elements.set(index, null);
        }

        @Override
        public void setSlot(int index, Element element) {
            if (index < 0 || index >= GenerationMenu.DISPLAY_SLOTS) {
                return;
            }
            if (!(element instanceof NeoElement neoElement)) {
                return;
            }
            container.setItem(index, neoElement.stack);
            elements.set(index, neoElement);
        }

        @Override
        public void open() {
            MenuConstructor constructor = (containerId, inventory, who) ->
                    new GenerationMenu(containerId, inventory, container) {
                        @Override
                        void onClickSlot(int slotId, int button, boolean quickMove) {
                            handleClick(slotId, button, quickMove);
                        }
                    };
            player.openMenu(new SimpleMenuProvider(constructor, title));
        }

        @Override
        public void close() {
            player.closeContainer();
        }

        private void handleClick(int slotId, int button, boolean quickMove) {
            if (slotId < 0 || slotId >= elements.size()) {
                return;
            }
            Element element = elements.get(slotId);
            if (element instanceof NeoElement neoElement && neoElement.callback != null) {
                neoElement.callback.onClick(map(button, quickMove));
            }
        }
    }

    /**
     * Translates a raw click into the mod's own click kind.
     *
     * <p>Vanilla keeps the button index unchanged for shift-clicks and reports the modifier through
     * the click enum instead, so {@code quickMove} is what separates a plain left click from a
     * shift-left click. Without it the icon picker and warp editor bindings never fire.
     */
    private static ClickType map(int button, boolean quickMove) {
        return switch (button) {
            case 1 -> quickMove ? ClickType.MOUSE_RIGHT_SHIFT : ClickType.MOUSE_RIGHT;
            case 2 -> ClickType.MOUSE_MIDDLE;
            default -> quickMove ? ClickType.MOUSE_LEFT_SHIFT : ClickType.MOUSE_LEFT;
        };
    }
}
