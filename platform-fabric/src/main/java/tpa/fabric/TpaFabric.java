package tpa.fabric;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;

import tpa.Constants;
import tpa.TpaMod;
import tpa.compat.CompatBootstrap;
import tpa.gui.TpaGuiBase;

public class TpaFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        // Quilt Loader runs this entrypoint too, and reports itself as the quilt_loader mod.
        TpaMod.MOD_LOADER =
                FabricLoader.getInstance().isModLoaded("quilt_loader") ? "Quilt" : "Fabric";
        Constants.VERSION =
                FabricLoader.getInstance()
                        .getModContainer(Constants.MOD_ID)
                        .map(m -> m.getMetadata().getVersion().getFriendlyString())
                        .orElse(Constants.VERSION);
        TpaGuiBase.setBackend(new FabricGuiBackend());
        CompatBootstrap.install();
    }
}
