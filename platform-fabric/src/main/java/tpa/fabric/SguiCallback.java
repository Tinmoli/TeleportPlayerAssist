package tpa.fabric;

import eu.pb4.sgui.api.elements.GuiElementBuilder;

import tpa.Constants;
import tpa.gui.ClickCallback;
import tpa.gui.ClickType;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

/**
 * Installs a click handler on an SGUI builder across SGUI API generations.
 *
 * <p>SGUI moved its callback interface: 1.x uses {@code GuiElementInterface.ClickCallback}
 * ({@code click(int, ClickType, SlotActionType, SlotGuiInterface)}), while 2.x uses the nested
 * {@code GuiElement.ClickCallback}. They are unrelated types, so the handler is built as a dynamic
 * proxy over whichever interface the loaded SGUI actually declares. That keeps a single source tree
 * working from SGUI 1.2 through 2.2 without conditional compilation.
 */
final class SguiCallback {

    /** Callback interface names, most recent first. */
    private static final String[] CANDIDATES = {
        "eu.pb4.sgui.api.elements.GuiElement$ClickCallback",
        "eu.pb4.sgui.api.elements.GuiElementInterface$ClickCallback",
        "eu.pb4.sgui.api.elements.GuiElementInterface$ItemClickCallback"
    };

    private static final Class<?> CALLBACK_TYPE = findType();
    private static final Method SETTER = findSetter();

    private SguiCallback() {}

    private static Class<?> findType() {
        for (String name : CANDIDATES) {
            try {
                return Class.forName(name);
            } catch (ClassNotFoundException ignored) {
                // Try the next generation.
            }
        }
        Constants.LOGGER.warn(
                "No known SGUI click callback interface found; GUI clicks will not work.");
        return null;
    }

    private static Method findSetter() {
        if (CALLBACK_TYPE == null) return null;
        try {
            return GuiElementBuilder.class.getMethod("setCallback", CALLBACK_TYPE);
        } catch (NoSuchMethodException missing) {
            Constants.LOGGER.warn(
                    "SGUI builder has no setCallback accepting {}; GUI clicks will not work.",
                    CALLBACK_TYPE.getSimpleName());
            return null;
        }
    }

    /** Registers {@code callback} on the builder, adapting to the installed SGUI generation. */
    static void install(GuiElementBuilder builder, ClickCallback callback) {
        if (SETTER == null || callback == null) return;
        InvocationHandler handler = (proxy, method, args) -> {
            if ("click".equals(method.getName()) && args != null && args.length >= 2) {
                callback.onClick(map(args[1]));
                return null;
            }
            return null;
        };
        Object proxy = Proxy.newProxyInstance(
                SguiCallback.class.getClassLoader(), new Class<?>[] {CALLBACK_TYPE}, handler);
        try {
            SETTER.invoke(builder, proxy);
        } catch (ReflectiveOperationException exception) {
            Constants.LOGGER.warn("Could not register the GUI click handler: {}",
                    exception.toString());
        }
    }

    /** Maps SGUI's own click enum onto this mod's neutral one. */
    private static ClickType map(Object sguiType) {
        if (sguiType == null) return ClickType.MOUSE_LEFT;
        return switch (sguiType.toString()) {
            case "MOUSE_RIGHT" -> ClickType.MOUSE_RIGHT;
            case "MOUSE_MIDDLE" -> ClickType.MOUSE_MIDDLE;
            case "MOUSE_LEFT_SHIFT" -> ClickType.MOUSE_LEFT_SHIFT;
            case "MOUSE_RIGHT_SHIFT" -> ClickType.MOUSE_RIGHT_SHIFT;
            default -> ClickType.MOUSE_LEFT;
        };
    }
}
