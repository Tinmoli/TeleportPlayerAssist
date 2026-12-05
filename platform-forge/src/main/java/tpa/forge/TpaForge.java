package tpa.forge;

import net.minecraftforge.fml.common.Mod;

import tpa.Constants;
import tpa.TpaMod;
import tpa.compat.CompatBootstrap;
import tpa.gui.TpaGuiBase;

import java.lang.reflect.Method;

/**
 * Forge entry point.
 *
 * <p>Only loader identity and the GUI backend are platform-specific here: the server lifecycle
 * (start, per-tick, stop) is driven by the shared mixins in {@code tpa.mixin}, which target
 * vanilla classes and therefore behave identically on every loader.
 *
 * <p>The constructor must take no arguments. Forge looks up the mod constructor reflectively and
 * accepts exactly two shapes: one taking the {@code FMLJavaModLoadingContext} of that release, or a
 * no-argument one. The context type itself changed shape across releases (the 1.21 line dropped
 * {@code getContainer}, the 26.x line replaced the event bus with a bus group), and one release
 * only ever tries the no-argument form. A no-argument constructor is therefore the only shape that
 * loads on all of them.
 */
@Mod(Constants.MOD_ID)
public final class TpaForge {

    private static final String MOD_LIST = "net.minecraftforge.fml.ModList";

    public TpaForge() {
        TpaMod.MOD_LOADER = "Forge";
        Constants.VERSION = resolveVersion();
        TpaGuiBase.setBackend(new ForgeGuiBackend());
        CompatBootstrap.install();
    }

    /**
     * Reads this mod's version from the loader registry.
     *
     * <p>Done reflectively because the registry accessors moved: up to 1.21.11 the container lookup
     * is an instance method reached through {@code ModList.get()}, while 26.x made every accessor
     * static and removed the instance getter. Reflection keeps one source file valid for both.
     */
    private static String resolveVersion() {
        try {
            Class<?> modListClass = Class.forName(MOD_LIST);
            Object modList = null;
            try {
                modList = modListClass.getMethod("get").invoke(null);
            } catch (NoSuchMethodException ignored) {
                // 26.x: accessors are static, so there is no instance to hold on to.
            }
            Method lookup = modListClass.getMethod("getModContainerById", String.class);
            Object container = unwrap(lookup.invoke(modList, Constants.MOD_ID));
            Object info = container.getClass().getMethod("getModInfo").invoke(container);
            return String.valueOf(info.getClass().getMethod("getVersion").invoke(info));
        } catch (ReflectiveOperationException | RuntimeException e) {
            Constants.LOGGER.warn("Could not read the mod version from the loader registry", e);
            return Constants.VERSION;
        }
    }

    /** Extracts the value of an {@code Optional}; a missing entry yields {@code null}. */
    private static Object unwrap(Object optional) throws ReflectiveOperationException {
        return optional.getClass().getMethod("orElse", Object.class).invoke(optional, (Object) null);
    }
}
