package tpa.gui;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;

/**
 * Shared GUI shell: owns the platform-neutral {@link GuiBackend.Gui} and exposes only the
 * operations business GUIs need. Subclasses build slots in {@link #build()} and never touch a
 * loader-specific class.
 */
public abstract class TpaGuiBase {

    private static GuiBackend backend;

    /** Called once by the platform entrypoint before any GUI opens. */
    public static void setBackend(GuiBackend value) {
        backend = value;
    }

    protected final ServerPlayer player;
    private GuiBackend.Gui gui;

    protected TpaGuiBase(ServerPlayer player) {
        this.player = player;
    }

    /** Creates the underlying GUI; call from the subclass constructor before building slots. */
    protected final void init(Component title) {
        if (backend == null) {
            throw new IllegalStateException("GuiBackend not registered");
        }
        gui = backend.create(player, GuiBackend.Type.GENERIC_9x6, title);
    }

    protected final int getSize() {
        return gui.getSize();
    }

    protected final void setTitle(Component title) {
        gui.setTitle(title);
    }

    protected final void clearSlot(int index) {
        gui.clearSlot(index);
    }

    protected final void setSlot(int index, GuiBackend.Element element) {
        gui.setSlot(index, element.build());
    }

    protected final GuiBackend.Element element(Item item) {
        return backend.element(item);
    }

    public final void open() {
        gui.open();
    }

    protected final void close() {
        gui.close();
    }

    /** Rebuilds every slot; subclasses override to (re)populate the GUI. */
    protected abstract void build();
}
