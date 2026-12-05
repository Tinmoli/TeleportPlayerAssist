package tpa.compattransitional;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;

import tpa.compat.Profiles;

import java.lang.reflect.Method;
import java.util.UUID;

/**
 * GameProfile accessors.
 *
 * <p>authlib changed shape partway through this mod's supported range: older builds expose bean
 * accessors ({@code getId}, {@code getName}, {@code getProperties}, {@code Property#getValue}),
 * newer ones are records ({@code id}, {@code name}, {@code properties}, {@code Property#value}).
 * The accessors here resolve whichever form the loaded authlib provides, so a single source tree
 * compiles and runs against every supported Minecraft version without conditional compilation.
 */
public final class GenerationProfiles implements Profiles.Impl {

    private static final Method PROFILE_ID = pick(GameProfile.class, "id", "getId");
    private static final Method PROFILE_NAME = pick(GameProfile.class, "name", "getName");
    private static final Method PROFILE_PROPERTIES =
            pick(GameProfile.class, "properties", "getProperties");
    private static final Method PROPERTY_VALUE = pick(Property.class, "value", "getValue");
    private static final Method PROPERTY_SIGNATURE =
            pick(Property.class, "signature", "getSignature");

    /** Returns the first of {@code names} that exists on {@code type}, or {@code null}. */
    private static Method pick(Class<?> type, String... names) {
        for (String name : names) {
            try {
                return type.getMethod(name);
            } catch (NoSuchMethodException ignored) {
                // Try the next spelling.
            }
        }
        return null;
    }

    private static Object call(Method method, Object target) {
        if (method == null || target == null) return null;
        try {
            return method.invoke(target);
        } catch (ReflectiveOperationException exception) {
            return null;
        }
    }

    @Override
    public UUID id(GameProfile profile) {
        return (UUID) call(PROFILE_ID, profile);
    }

    @Override
    public String name(GameProfile profile) {
        String name = (String) call(PROFILE_NAME, profile);
        return name == null ? "" : name;
    }

    @Override
    public boolean hasTextures(GameProfile profile) {
        PropertyMap properties = (PropertyMap) call(PROFILE_PROPERTIES, profile);
        return properties != null && !properties.isEmpty() && properties.containsKey("textures");
    }

    @Override
    public PropertyMap properties(GameProfile profile) {
        return (PropertyMap) call(PROFILE_PROPERTIES, profile);
    }

    @Override
    public String propertyValue(Property property) {
        return (String) call(PROPERTY_VALUE, property);
    }

    @Override
    public String propertySignature(Property property) {
        return (String) call(PROPERTY_SIGNATURE, property);
    }
}
