package tpa.mixin;

import net.minecraft.server.MinecraftServer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import tpa.TpaMod;
import tpa.rtp.RtpManager;
import tpa.update.UpdateChecker;

@Mixin(MinecraftServer.class)
public class RtpTickMixin {
    @Inject(method = "tickServer", at = @At("RETURN"))
    private void tickRtp(CallbackInfo ci) {
        MinecraftServer server = (MinecraftServer) (Object) this;
        // Fallback: if ServerStartMixin ever fails to apply, initialize here on the first tick.
        TpaMod.ensureInitialized(server);
        RtpManager.tick(server);
        UpdateChecker.tick(server);
    }

    @Inject(method = "stopServer", at = @At("HEAD"))
    private void stopRtp(CallbackInfo ci) {
        RtpManager.reset(true);
        UpdateChecker.reset();
    }
}
