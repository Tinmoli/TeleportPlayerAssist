package tpa.fabric;

import eu.pb4.sgui.api.elements.GuiElementBuilder;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tooltip suppression for SGUI item stacks.
 *
 * <p>SGUI 1.2.x (bundled for 1.20.1) predates {@code hideTooltip}/{@code hideDefaultTooltip}, so
 * the setter is resolved once and simply skipped when absent: the stack then keeps its normal
 * tooltip instead of breaking the GUI.
 */
final class TooltipToggle {

    private static final Map<String, Method> METHODS = new ConcurrentHashMap<>();
    private static final Method MISSING = null;

    private TooltipToggle() {}

    static void hide(GuiElementBuilder builder, String methodName) {
        Method method = METHODS.computeIfAbsent(methodName, name -> {
            try {
                return GuiElementBuilder.class.getMethod(name);
            } catch (NoSuchMethodException missing) {
                return MISSING;
            }
        });
        if (method == null) return;
        try {
            method.invoke(builder);
        } catch (ReflectiveOperationException ignored) {
            // Tooltip suppression is cosmetic; never let it break a menu.
        }
    }
}
