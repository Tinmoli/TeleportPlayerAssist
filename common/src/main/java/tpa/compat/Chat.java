package tpa.compat;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * Interactive chat components.
 *
 * <p>The builders behind hover text and click commands were both rewritten: 1.20.1 - 1.21.1
 * construct {@code HoverEvent}/{@code ClickEvent} from an action enum, 1.21.2+ use records such
 * as {@code HoverEvent.ShowText} and {@code ClickEvent.RunCommand}.
 */
public final class Chat {

    public interface Impl {

        /** Attaches a text tooltip shown while hovering. */
        MutableComponent tooltip(MutableComponent component, Component tooltip);

        /** Makes the component run {@code command} when clicked. */
        MutableComponent runCommand(MutableComponent component, String command);

        /** Makes the component open {@code url} in a browser when clicked. */
        MutableComponent openUrl(MutableComponent component, String url);
    }

    private static Impl impl;

    public static void setImpl(Impl value) {
        impl = value;
    }

    private static Impl impl() {
        if (impl == null) {
            throw new IllegalStateException("Chat compat not registered");
        }
        return impl;
    }

    public static MutableComponent tooltip(MutableComponent component, Component tooltip) {
        return impl().tooltip(component, tooltip);
    }

    public static MutableComponent runCommand(MutableComponent component, String command) {
        return impl().runCommand(component, command);
    }

    public static MutableComponent openUrl(MutableComponent component, String url) {
        return impl().openUrl(component, url);
    }

    /** Convenience: a label that shows {@code tooltip} on hover and runs {@code command} on click. */
    public static MutableComponent button(
            MutableComponent label, Component tooltip, String command) {
        return runCommand(tooltip(label, tooltip), command);
    }
}
