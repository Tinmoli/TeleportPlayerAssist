package tpa.neoforge;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

import tpa.Constants;
import tpa.TpaMod;
import tpa.compat.CompatBootstrap;
import tpa.gui.TpaGuiBase;

/**
 * NeoForge entry point.
 *
 * <p>Only loader identity and the GUI backend are platform-specific: the server lifecycle is driven
 * by the shared mixins in {@code tpa.mixin}, which target vanilla classes.
 */
@Mod(Constants.MOD_ID)
public final class TpaNeoForge {

    public TpaNeoForge(IEventBus modBus, ModContainer container) {
        TpaMod.MOD_LOADER = "NeoForge";
        Constants.VERSION = container.getModInfo().getVersion().toString();
        TpaGuiBase.setBackend(new NeoForgeGuiBackend());
        CompatBootstrap.install();
    }
}
