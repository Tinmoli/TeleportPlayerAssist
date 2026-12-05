package tpa.gui;

import tpa.config.ConfigManager;
import tpa.compat.Permissions;
import static tpa.language.LanguageManager.getTranslatedText;
import static tpa.util.MessageService.sendPlayerMessage;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import tpa.Constants;
import tpa.compat.Ids;
import tpa.storage.NamedLocation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Paginated picker containing every vanilla Minecraft item. */
public class IconPickerGui extends TpaGuiBase {
    private static final int PAGE_SIZE = 45;

    /** Registry scan result; the registry is frozen after server start, so one build is enough. */
    private static volatile List<Item> vanillaItemsCache;

    private final NamedLocation location;
    private final Runnable returnToParent;
    private final boolean warp;
    private final List<Item> icons;
    private int page;

    /**
     * Set once the picker has acted and closed itself.
     *
     * <p>Closing a chest GUI does not swallow the clicks the client already sent. Holding shift and
     * the left button while the icon picker opens made the client deliver a second click to the
     * still-mounted container, which ran the callback again and closed the freshly reopened parent
     * screen. Latched so a single visit can only ever act once.
     */
    private boolean closing;

    /** Monotonic open time, used to swallow the click that opened the picker. */
    private final long openedAt = System.nanoTime();

    /** Clicks arriving sooner than this after opening are treated as the opening click. */
    private static final long OPEN_GRACE_NANOS = 250_000_000L;

    public IconPickerGui(
            ServerPlayer player, NamedLocation location, boolean warp, Runnable returnToParent) {
        super(player);
        this.location = location;
        this.warp = warp;
        this.returnToParent = returnToParent;
        this.icons = vanillaItems();
        init(
                getTranslatedText(
                                "gui.teleport_commands.icon_picker.title",
                                player,
                                Component.literal(location.getName()))
                        .withStyle(ChatFormatting.YELLOW));
        build();
    }

    /** Returns every vanilla item, sorted by id, building the list at most once per JVM. */
    private static List<Item> vanillaItems() {
        List<Item> cached = vanillaItemsCache;
        if (cached != null) return cached;
        synchronized (IconPickerGui.class) {
            cached = vanillaItemsCache;
            if (cached == null) {
                List<Item> result = new ArrayList<>();
                for (Item item : BuiltInRegistries.ITEM) {
                    String id = Ids.itemId(item);
                    if (item != Items.AIR && id.startsWith("minecraft:")) {
                        result.add(item);
                    }
                }
                result.sort(Comparator.comparing(Ids::itemId));
                cached = List.copyOf(result);
                vanillaItemsCache = cached;
            }
        }
        return cached;
    }

    protected void build() {
        for (int i = 0; i < getSize(); i++) {
            clearSlot(i);
        }

        int start = page * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, icons.size());
        for (int i = start; i < end; i++) {
            Item item = icons.get(i);
            String id = Ids.itemId(item);
            setSlot(
                    i - start,
                    element(item)
                            .hideDefaultTooltip()
                            .addLoreLine(
                                    Component.literal(id)
                                            .withStyle(ChatFormatting.DARK_GRAY))
                            .addLoreLine(
                                    getTranslatedText(
                                                    "gui.teleport_commands.icon_picker.select",
                                                    player)
                                            .withStyle(ChatFormatting.YELLOW))
                            .setCallback(
                                    type -> {
                                        if (!isSelectionClick(type)) return;
                                        select(item);
                                    })
                            .build());
        }

        fillNavigation();
    }

    /**
     * True for a plain left or right click. Shift variants are dropped: the shift-left press that
     * opens this screen from the homes list keeps arriving while the key is held, and acting on it
     * closes the picker immediately.
     */
    private boolean isSelectionClick(ClickType type) {
        if (closing) return false;
        if (System.nanoTime() - openedAt < OPEN_GRACE_NANOS) return false;
        return type == ClickType.MOUSE_LEFT || type == ClickType.MOUSE_RIGHT;
    }

    private void fillNavigation() {
        for (int i = 45; i < 54; i++) {
            setSlot(i, element(GuiItems.background()).hideTooltip().build());
        }

        if (page > 0) {
            setSlot(
                    45,
                    element(Items.ARROW)
                            .setName(
                                    getTranslatedText(
                                                    "gui.teleport_commands.common.prev_page",
                                                    player)
                                            .withStyle(ChatFormatting.WHITE))
                            .setCallback(
                                    type -> {
                                        page--;
                                        build();
                                    })
                            .build());
        }

        setSlot(
                48,
                element(Items.BARRIER)
                        .setName(
                                getTranslatedText("gui.teleport_commands.icon_picker.back", player)
                                        .withStyle(ChatFormatting.RED))
                        .setCallback(type -> goBack())
                        .build());

        setSlot(
                50,
                element(Items.ENDER_EYE)
                        .setName(
                                getTranslatedText("gui.teleport_commands.icon_picker.reset", player)
                                        .withStyle(ChatFormatting.YELLOW))
                        .setCallback(type -> reset())
                        .build());

        if ((page + 1) * PAGE_SIZE < icons.size()) {
            setSlot(
                    53,
                    element(Items.ARROW)
                            .setName(
                                    getTranslatedText(
                                                    "gui.teleport_commands.common.next_page",
                                                    player)
                                            .withStyle(ChatFormatting.WHITE))
                            .setCallback(
                                    type -> {
                                        page++;
                                        build();
                                    })
                            .build());
        }
    }

    private void select(Item item) {
        if (!canModify()) {
            close();
            return;
        }
        try {
            location.setIcon(Ids.itemId(item));
            sendPlayerMessage(
                    player,
                    getTranslatedText(
                                    warp
                                            ? "gui.teleport_commands.warps.icon_set"
                                            : "gui.teleport_commands.homes.icon_set",
                                    player)
                            .withStyle(ChatFormatting.GREEN),
                    true);
            goBack();
        } catch (Exception e) {
            Constants.LOGGER.error("Error setting location icon", e);
        }
    }

    private void reset() {
        if (!canModify()) {
            close();
            return;
        }
        try {
            location.setIcon("");
            sendPlayerMessage(
                    player,
                    getTranslatedText(
                                    warp
                                            ? "gui.teleport_commands.warps.icon_reset"
                                            : "gui.teleport_commands.homes.icon_reset",
                                    player)
                            .withStyle(ChatFormatting.GREEN),
                    true);
            goBack();
        } catch (Exception e) {
            Constants.LOGGER.error("Error resetting location icon", e);
        }
    }

    private void goBack() {
        if (closing) return;
        closing = true;
        close();
        returnToParent.run();
    }

    private boolean canModify() {
        return warp
                ? ConfigManager.CONFIG.warp.isEnabled()
                        && Permissions.isOwner(player.createCommandSourceStack())
                : ConfigManager.CONFIG.home.isEnabled();
    }
}
