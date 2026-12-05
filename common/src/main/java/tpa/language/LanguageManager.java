package tpa.language;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

import tpa.Constants;
import tpa.TpaMod;
import tpa.config.ConfigManager;

import java.io.FileInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class LanguageManager {
    private static final ConcurrentHashMap<String, Map<String, String>> langCache =
            new ConcurrentHashMap<>();
    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("%(\\d+)%");
    private static final Pattern SAFE_LANG_PATTERN = Pattern.compile("^[a-z0-9_-]{1,32}$");
    private static final String FALLBACK_LANG = "zh_cn";
    private static final String[] BUILTIN_LANGS = {"en_us", "zh_cn"};
    /** Key namespaces this mod has always used; a key below them was bundled at some point. */
    private static final String[] OWNED_KEY_PREFIXES = {
        "commands.teleport_commands.", "gui.teleport_commands."
    };
    private static final Gson LANG_GSON = new GsonBuilder().setPrettyPrinting().create();

    public static void clearLangCache() {
        langCache.clear();
    }

    public static MutableComponent getTranslatedText(
            String key, ServerPlayer player, MutableComponent... args) {
        String configuredLang = configuredLanguage();

        // 1. Try configured language (uses cache)
        String value = getFromCache(configuredLang, key);

        // 2. Fallback to en_us
        if (value == null && !configuredLang.equals("en_us")) {
            value = getFromCache("en_us", key);
        }

        if (value == null) {
            Constants.LOGGER.error(
                    "Key \"{}\" not found in any language file in lang/ directory, sending raw key"
                            + " as fallback.",
                    key);
            return Component.literal(key);
        }

        return buildComponent(value, PLACEHOLDER_PATTERN, args);
    }

    /** Reject anything that is not a plain lang code so no path traversal can reach resolve(). */
    private static String sanitizeLang(String lang) {
        if (lang != null && SAFE_LANG_PATTERN.matcher(lang).matches()) return lang;
        Constants.LOGGER.warn(
                "Invalid language '{}' in config; falling back to {}.", lang, FALLBACK_LANG);
        return FALLBACK_LANG;
    }

    /** Configured language code, lower-cased and reduced to a value safe to use as a file name. */
    private static String configuredLanguage() {
        String configured =
                (ConfigManager.CONFIG != null)
                        ? ConfigManager.CONFIG.language.toLowerCase(Locale.ROOT)
                        : FALLBACK_LANG;
        return sanitizeLang(configured);
    }

    /** Load the configured language eagerly so a broken file is reported at startup, not on first use. */
    private static void preloadConfiguredLanguage() {
        String configured = configuredLanguage();
        Map<String, String> entries = langCache.computeIfAbsent(configured, l -> loadLangFile(l));
        Constants.LOGGER.info("Language '{}' loaded with {} keys.", configured, entries.size());
    }

    private static String getFromCache(String lang, String key) {
        String safeLang = sanitizeLang(lang);
        Map<String, String> entries = langCache.computeIfAbsent(safeLang, l -> loadLangFile(l));
        return entries.get(key);
    }

    private static Map<String, String> loadLangFile(String lang) {
        try {
            Path langDir = TpaMod.LANG_DIR.toAbsolutePath().normalize();
            Path langFile = langDir.resolve(lang + ".json").normalize();
            if (!langFile.startsWith(langDir)) {
                Constants.LOGGER.warn("Language path '{}' escapes the lang directory; ignored.", lang);
                return Collections.emptyMap();
            }
            if (!langFile.toFile().exists()) return Collections.emptyMap();

            try (Reader reader =
                    new InputStreamReader(
                            new FileInputStream(langFile.toFile()), StandardCharsets.UTF_8)) {
                JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
                Map<String, String> map = new HashMap<>();
                for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
                    JsonElement value = entry.getValue();
                    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
                        Constants.LOGGER.warn(
                                "Language file '{}': key '{}' is not a string; skipped.",
                                lang,
                                entry.getKey());
                        continue;
                    }
                    map.put(entry.getKey(), value.getAsString());
                }
                return Collections.unmodifiableMap(map);
            }
        } catch (Exception e) {
            Constants.LOGGER.error("Failed to load language file for '{}': ", lang, e);
            return Collections.emptyMap();
        }
    }

    private static MutableComponent buildComponent(
            String translation, Pattern pattern, MutableComponent... args) {
        Matcher matcher = pattern.matcher(translation);
        MutableComponent component = Component.literal("");
        int lastIndex = 0;

        while (matcher.find()) {
            component.append(Component.literal(translation.substring(lastIndex, matcher.start())));
            int index = Integer.parseInt(matcher.group(1));
            if (args != null && index < args.length) {
                component.append(args[index]);
            }
            lastIndex = matcher.end();
        }
        component.append(translation.substring(lastIndex));
        return component;
    }

    /**
     * Synchronizes the language files on disk with the bundled ones.
     *
     * <p>The bundled languages are always synchronized. The language named in the config is
     * synchronized as well when its file already exists, so a user who renamed the language to a
     * custom code only has to translate the values: every key the bundled defaults define is added
     * automatically.
     */
    public static void syncBuiltinLangFiles() {
        try {
            Files.createDirectories(TpaMod.LANG_DIR);
            JsonObject defaults = loadBundledLanguage(FALLBACK_LANG);
            for (String lang : BUILTIN_LANGS) {
                JsonObject bundled = FALLBACK_LANG.equals(lang) ? defaults : loadBundledLanguage(lang);
                if (bundled == null) continue;
                synchronizeLanguageFile(lang, bundled);
            }
            String configured = configuredLanguage();
            // A custom language is only synchronized once its file exists: creating it here would
            // hide a typo in the config behind a verbatim copy of the fallback language.
            if (defaults != null && !isBuiltinLanguage(configured)) {
                Path customFile = resolveLanguageFile(configured);
                if (customFile != null && Files.exists(customFile)) {
                    synchronizeLanguageFile(configured, defaults);
                }
            }
            clearLangCache();
            preloadConfiguredLanguage();
        } catch (Exception e) {
            Constants.LOGGER.error("Failed to synchronize language files! => ", e);
        }
    }

    private static boolean isBuiltinLanguage(String lang) {
        for (String builtin : BUILTIN_LANGS) {
            if (builtin.equals(lang)) return true;
        }
        return false;
    }

    /** True when the key belongs to a namespace this mod itself ships translations for. */
    private static boolean isOwnedKey(String key) {
        for (String prefix : OWNED_KEY_PREFIXES) {
            if (key.startsWith(prefix)) return true;
        }
        return false;
    }

    /** Reads a bundled language file from the jar, or returns null when it cannot be read. */
    private static JsonObject loadBundledLanguage(String lang) {
        String resourcePath = String.format(Locale.ROOT, "/assets/%s/lang/%s.json", Constants.MOD_ID, lang);
        try (InputStream stream = TpaMod.class.getResourceAsStream(resourcePath)) {
            if (stream == null) {
                Constants.LOGGER.error("Bundled language resource was not found: {}", resourcePath);
                return null;
            }
            try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                return JsonParser.parseReader(reader).getAsJsonObject();
            }
        } catch (Exception e) {
            Constants.LOGGER.error(
                    "Bundled language resource could not be read: {}", resourcePath, e);
            return null;
        }
    }

    /** Resolves lang/&lt;lang&gt;.json and rejects anything that escapes the lang directory. */
    private static Path resolveLanguageFile(String lang) {
        Path langDir = TpaMod.LANG_DIR.toAbsolutePath().normalize();
        Path langFile = langDir.resolve(lang + ".json").normalize();
        if (!langFile.startsWith(langDir)) {
            Constants.LOGGER.warn("Language path '{}' escapes the lang directory; ignored.", lang);
            return null;
        }
        return langFile;
    }

    /**
     * Merges one user language file with the bundled defaults.
     *
     * <p>A key the user already translated keeps its value; a key that is new in the bundle takes the
     * bundled value. Keys inside this mod's own namespaces that the bundle no longer defines are
     * removed, which is how a key dropped by a newer version disappears from an existing
     * installation. Keys outside those namespaces can never have been bundled by this mod, so they
     * are kept verbatim instead of being deleted together with the stale ones.
     *
     * <p>Only one line is logged per file, and only when the file actually changed: a restart must
     * not repeat the same reminder on every start.
     */
    private static void synchronizeLanguageFile(String lang, JsonObject bundled) throws Exception {
        Path destination = resolveLanguageFile(lang);
        if (destination == null) return;

        JsonObject existing = new JsonObject();
        boolean invalidExistingFile = false;
        boolean fileExisted = Files.exists(destination);

        if (fileExisted && Files.size(destination) > 0) {
            try (Reader reader = Files.newBufferedReader(destination, StandardCharsets.UTF_8)) {
                existing = JsonParser.parseReader(reader).getAsJsonObject();
            } catch (Exception e) {
                invalidExistingFile = true;
                Path backup =
                        TpaMod.LANG_DIR.resolve(
                                lang + ".json.invalid-" + System.currentTimeMillis() + ".bak");
                Files.copy(destination, backup, StandardCopyOption.REPLACE_EXISTING);
                Constants.LOGGER.warn(
                        "Invalid language file {} was backed up to {} and will be rebuilt.",
                        destination,
                        backup);
            }
        }

        JsonObject synchronizedEntries = new JsonObject();
        int added = 0;
        int kept = 0;

        for (var entry : bundled.entrySet()) {
            String key = entry.getKey();
            JsonElement existingValue = existing.get(key);
            if (existingValue != null
                    && existingValue.isJsonPrimitive()
                    && existingValue.getAsJsonPrimitive().isString()) {
                synchronizedEntries.add(key, existingValue.deepCopy());
                kept++;
            } else {
                synchronizedEntries.add(key, entry.getValue().deepCopy());
                added++;
            }
        }

        int removed = 0;
        int custom = 0;
        for (var entry : existing.entrySet()) {
            String key = entry.getKey();
            if (bundled.has(key)) continue;
            if (isOwnedKey(key)) {
                // Bundled once, dropped since: the user file must not keep it either.
                removed++;
                continue;
            }
            synchronizedEntries.add(key, entry.getValue().deepCopy());
            custom++;
        }

        boolean changed = invalidExistingFile || !fileExisted || added > 0 || removed > 0;
        if (!changed) {
            Constants.LOGGER.debug("Language file {} is already up to date.", lang);
            return;
        }

        writeLanguageFileAtomically(destination, synchronizedEntries);
        Constants.LOGGER.info(
                "Language file {} synchronized (added: {}, removed: {}, kept: {}, custom: {}).",
                lang,
                added,
                removed,
                kept,
                custom);
    }

    private static void writeLanguageFileAtomically(Path destination, JsonObject entries)
            throws Exception {
        Path temporary = destination.resolveSibling(destination.getFileName() + ".tmp");
        try (Writer writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
            LANG_GSON.toJson(entries, writer);
        }

        try {
            Files.move(
                    temporary,
                    destination,
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
