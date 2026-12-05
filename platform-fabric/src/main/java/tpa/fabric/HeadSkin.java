package tpa.fabric;

import com.mojang.authlib.GameProfile;

import eu.pb4.sgui.api.elements.GuiElementBuilder;

import net.minecraft.server.MinecraftServer;

import tpa.Constants;
import tpa.TpaMod;
import tpa.compat.Profiles;

import java.lang.reflect.Method;

/**
 * Applies a skin profile to an SGUI player head.
 *
 * <p>SGUI renamed this helper across versions: 26.x exposes {@code setProfile(GameProfile)}, while
 * 1.20.1 - 1.21.1 exposes {@code setSkullOwner(GameProfile, MinecraftServer)}. The matching method
 * is resolved once, so the per-slot cost stays a plain reflective call.
 */
final class HeadSkin {

    private static final Method SETTER = resolve();
    private static final boolean NEEDS_SERVER = SETTER != null && SETTER.getParameterCount() == 2;

    private HeadSkin() {}

    private static Method resolve() {
        try {
            return GuiElementBuilder.class.getMethod("setProfile", GameProfile.class);
        } catch (NoSuchMethodException ignored) {
            // Older SGUI: fall through to the skull-owner variant.
        }
        try {
            return GuiElementBuilder.class.getMethod(
                    "setSkullOwner", GameProfile.class, MinecraftServer.class);
        } catch (NoSuchMethodException missing) {
            Constants.LOGGER.warn(
                    "SGUI exposes neither setProfile nor setSkullOwner; player heads will use the"
                            + " default skin.");
            return null;
        }
    }

    static void apply(GuiElementBuilder builder, GameProfile profile) {
        if (SETTER == null || profile == null) return;
        if (!Profiles.hasTextures(profile)) {
            // A profile without the textures property can only render the default head. Logged at
            // debug level so an offline-mode server is diagnosable without flooding the console.
            Constants.LOGGER.debug(
                    "Player head profile {} carries no textures property; showing the default head.",
                    Profiles.name(profile));
        }
        try {
            if (NEEDS_SERVER) {
                SETTER.invoke(builder, profile, TpaMod.SERVER);
            } else {
                SETTER.invoke(builder, profile);
            }
        } catch (ReflectiveOperationException exception) {
            Constants.LOGGER.warn("Could not apply a skin profile to a player head: {}",
                    exception.toString());
        }
    }
}