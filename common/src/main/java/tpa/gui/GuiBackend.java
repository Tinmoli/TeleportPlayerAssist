package tpa.gui;

import com.mojang.authlib.GameProfile;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;

/**
 * Platform-neutral GUI abstraction. Business GUI classes in this package only talk to this
 * interface; each loader platform ships one implementation.
 */
public interface GuiBackend {

    /** A single visual element placed into a GUI slot. */
    interface Element {

        Element setName(Component name);

        Element addLoreLine(Component line);

        Element hideTooltip();

        Element hideDefaultTooltip();

        Element setCallback(ClickCallback callback);

        /** Applies a player skin profile to a head item; other items ignore it. */
        Element setProfile(GameProfile profile);

        Element build();
    }

    /** A built, openable GUI. */
    interface Gui {

        int getSize();

        void setTitle(Component title);

        void clearSlot(int index);

        void setSlot(int index, Element element);

        void open();

        void close();
    }

    Element element(Item item);

    /** Creates a chest GUI for the player; type selects the row count. */
    Gui create(ServerPlayer player, GuiBackend.Type type, Component title);

    /** GUI size kinds; one value per vanilla chest menu type this mod uses. */
    enum Type {
        GENERIC_9x6
    }
}
