package tpa.compat;

import com.mojang.authlib.GameProfile;

/**
 * GameProfile accessors that moved between authlib versions.
 *
 * <p>authlib 10 turned {@code GameProfile} into a record: {@code id()}, {@code name()} and
 * {@code properties()} replace the older {@code getId()}, {@code getName()} and
 * {@code getProperties()} bean accessors.
 */
public final class Profiles {

    public interface Impl {

        /** Profile UUID, or {@code null} when the profile carries none. */
        java.util.UUID id(GameProfile profile);

        /** Profile name, or an empty string when the profile carries none. */
        String name(GameProfile profile);

        /** True when the profile carries a skin {@code textures} property. */
        boolean hasTextures(GameProfile profile);

        /** Mutable property map, so callers can attach a textures property. */
        com.mojang.authlib.properties.PropertyMap properties(GameProfile profile);

        /** Value of a property; authlib 10 renamed {@code getValue()} to {@code value()}. */
        String propertyValue(com.mojang.authlib.properties.Property property);

        /** Signature of a property, or {@code null} when unsigned. */
        String propertySignature(com.mojang.authlib.properties.Property property);
    }

    private static Impl impl;

    public static void setImpl(Impl value) {
        impl = value;
    }

    public static java.util.UUID id(GameProfile profile) {
        if (impl == null) {
            throw new IllegalStateException("Profiles compat not registered");
        }
        return impl.id(profile);
    }

    public static String name(GameProfile profile) {
        if (impl == null) {
            throw new IllegalStateException("Profiles compat not registered");
        }
        return impl.name(profile);
    }

    public static com.mojang.authlib.properties.PropertyMap properties(GameProfile profile) {
        if (impl == null) {
            throw new IllegalStateException("Profiles compat not registered");
        }
        return impl.properties(profile);
    }

    public static String propertyValue(com.mojang.authlib.properties.Property property) {
        if (impl == null) {
            throw new IllegalStateException("Profiles compat not registered");
        }
        return impl.propertyValue(property);
    }

    public static String propertySignature(com.mojang.authlib.properties.Property property) {
        if (impl == null) {
            throw new IllegalStateException("Profiles compat not registered");
        }
        return impl.propertySignature(property);
    }

    public static boolean hasTextures(GameProfile profile) {
        if (impl == null) {
            throw new IllegalStateException("Profiles compat not registered");
        }
        return impl.hasTextures(profile);
    }
}