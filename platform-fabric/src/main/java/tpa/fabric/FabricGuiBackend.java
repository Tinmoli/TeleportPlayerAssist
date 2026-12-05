package tpa.fabric;

import eu.pb4.sgui.api.elements.GuiElement;
import eu.pb4.sgui.api.elements.GuiElementBuilder;
import eu.pb4.sgui.api.gui.SimpleGui;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;

import tpa.gui.ClickCallback;
import tpa.gui.GuiBackend;

/** SGUI-backed implementation of the platform-neutral GUI abstraction. */
public final class FabricGuiBackend implements GuiBackend {

    @Override
    public Element element(Item item) {
        return new FabricElement(new GuiElementBuilder(item));
    }

    @Override
    public Gui create(ServerPlayer player, GuiBackend.Type type, Component title) {
        SimpleGui gui = new SimpleGui(MenuType.GENERIC_9x6, player, false);
        gui.setTitle(title);
        return new FabricGui(gui);
    }

    private static final class FabricElement implements Element {
        private final GuiElementBuilder builder;

        /**
         * Built element, cached so repeated {@link #build()} calls return the same instance.
         *
         * <p>SGUI consumes a {@code GuiElementBuilder} when it builds, and the callback lives on the
         * produced element. Building twice used to hand the GUI a fresh, callback-less element, which
         * is why clicks did nothing on the Fabric platform.
         */
        private GuiElement built;

        /** Mod-level click handler, forwarded to the slot when the GUI installs it. */
        private ClickCallback callback;

        private FabricElement(GuiElementBuilder builder) {
            this.builder = builder;
        }

        @Override
        public Element setName(Component name) {
            builder.setName(name);
            return this;
        }

        @Override
        public Element addLoreLine(Component line) {
            builder.addLoreLine(line);
            return this;
        }

        @Override
        public Element hideTooltip() {
            TooltipToggle.hide(builder, "hideTooltip");
            return this;
        }

        @Override
        public Element hideDefaultTooltip() {
            TooltipToggle.hide(builder, "hideDefaultTooltip");
            return this;
        }

        @Override
        public Element setProfile(com.mojang.authlib.GameProfile profile) {
            if (profile != null) HeadSkin.apply(builder, profile);
            return this;
        }

        @Override
        public Element setCallback(ClickCallback callback) {
            this.callback = callback;
            SguiCallback.install(builder, callback);
            return this;
        }

        @Override
        public Element build() {
            // Materialise lazily so options applied after the first build are still honoured for
            // later slots, but never hand out two different elements.
            this.built = builder.build();
            return this;
        }

        /** The single element instance for this slot. */
        GuiElement element() {
            if (built == null) built = builder.build();
            return built;
        }
    }

    private static final class FabricGui implements Gui {
        private final SimpleGui gui;

        private FabricGui(SimpleGui gui) {
            this.gui = gui;
        }

        @Override
        public int getSize() {
            return gui.getSize();
        }

        @Override
        public void setTitle(Component title) {
            gui.setTitle(title);
        }

        @Override
        public void clearSlot(int index) {
            gui.clearSlot(index);
        }

        @Override
        public void setSlot(int index, Element element) {
            if (!(element instanceof FabricElement fabricElement)) {
                throw new IllegalArgumentException("Element not created by this backend");
            }
            // The click handler is registered on the builder before build(), and the produced
            // element carries it. SGUI 2.x removed the (int, ItemStack, callback) slot overload, so
            // this element path is the one that works on every supported SGUI version.
            gui.setSlot(index, fabricElement.element());
        }

        @Override
        public void open() {
            gui.open();
        }

        @Override
        public void close() {
            gui.close();
        }
    }

}