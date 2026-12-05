package tpa.config;

import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.Yaml;

import tpa.Constants;
import tpa.TpaMod;

import java.io.FileInputStream;
import java.io.InputStream;
import java.io.StringWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ConfigManager {
    public static Path CONFIG_FILE;
    public static ModConfig CONFIG;

    public static void initialize() {
        CONFIG_FILE = TpaMod.CONFIG_DIR.resolve("config.yml");
        try {
            load();
        } catch (Exception exception) {
            // Startup must survive a config the server cannot read: fall back to in-memory
            // defaults so players can still join and the log tells the operator what broke.
            Constants.LOGGER.error(
                    "Error while initializing the config file! Using built-in defaults. => ",
                    exception);
            CONFIG = new ModConfig();
        }
    }

    public static void load() throws Exception {
        Files.createDirectories(TpaMod.CONFIG_DIR);
        if (!CONFIG_FILE.toFile().exists() || CONFIG_FILE.toFile().length() == 0) {
            Constants.LOGGER.warn("Config file not found or empty! Creating default config.");
            CONFIG = new ModConfig();
            save();
            Constants.LOGGER.info("Config created successfully!");
            return;
        }
        Map<String, Object> parsed = null;
        try (InputStream is = new FileInputStream(CONFIG_FILE.toFile())) {
            parsed = new Yaml().load(is);
        } catch (Exception exception) {
            // Broken YAML used to abort startup. Move the unreadable file aside instead, then
            // start from defaults: the server keeps running and the operator still has the
            // original bytes to copy values out of.
            Path broken = quarantineBrokenConfig();
            Constants.LOGGER.error(
                    "Config file could not be parsed; moved it to {}. Loading defaults.",
                    broken,
                    exception);
            CONFIG = new ModConfig();
            save();
            Constants.LOGGER.info("Config created successfully!");
            return;
        }
        if (parsed == null) {
            Constants.LOGGER.warn("Config file was empty! Loading defaults.");
            CONFIG = new ModConfig();
            save();
            return;
        }
        CONFIG = fromMap(parsed);
        if (migrate(CONFIG_FILE)) {
            // A structural change landed; reload so the in-memory copy matches the rewritten file.
            try (InputStream migrated = new FileInputStream(CONFIG_FILE.toFile())) {
                Map<String, Object> data = new Yaml().load(migrated);
                if (data != null) CONFIG = fromMap(data);
            }
        }
        boolean rewritten = false;
        if (hasMissingConfig(CONFIG_FILE)) {
            Constants.LOGGER.warn("Missing config keys detected! Adding them to config file.");
            Constants.LOGGER.info("Missing config keys have been automatically added.");
            reloadConfig();
            rewritten = true;
        }
        // Dropped keys are cleared before the rewrite below, so the same save() pass restores the
        // generated comments instead of refreshing a file that still carries the stale blocks.
        if (pruneStaleKeys()) {
            reloadConfig();
            rewritten = true;
        }
        if (rewritten) {
            save();
        } else {
            refreshComments();
        }
        Constants.LOGGER.info("Config loaded successfully!");
    }

    /** Moves an unreadable config out of the way so the next start can write a fresh one. */
    private static Path quarantineBrokenConfig() {
        Path broken =
                CONFIG_FILE.resolveSibling(
                        CONFIG_FILE.getFileName() + ".broken-" + System.currentTimeMillis());
        try {
            Files.move(CONFIG_FILE, broken, StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception exception) {
            Constants.LOGGER.warn(
                    "Could not move the broken config aside: {}", exception.toString());
        }
        return broken;
    }

    public static void save() throws Exception {
        Files.createDirectories(CONFIG_FILE.getParent());
        writeAtomically(
                CONFIG_FILE,
                "# TPA 模组配置文件\n" + "# 修改后执行 /tpareload 生效，也可以重启服务器\n\n"
                        + insertComments(dumpLayout()));
    }

    /**
     * Renders the current layout. The same output feeds the file and the known-path set used by
     * {@link #pruneStaleKeys()}, so a key that is not written here is by definition obsolete and
     * no second list can drift out of sync with it.
     */
    private static String dumpLayout() {
        ModConfig config = CONFIG;
        DumperOptions options = new DumperOptions();
        options.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
        options.setIndent(2);
        options.setPrettyFlow(true);
        Yaml yaml = new Yaml(options);

        LinkedHashMap<String, Object> root = new LinkedHashMap<>();
        // Recorded first so a migrated file is never re-processed on the next start.
        root.put(VERSION_KEY, CONFIG_VERSION);
        root.put("language", config.language);
        // Written right after the language so the shared teleport settings are the first block a
        // server owner sees: they apply to every command, not to one section.
        LinkedHashMap<String, Object> teleport = new LinkedHashMap<>();
        teleport.put("delay", config.teleport.delay);
        teleport.put("cancelOnMove", config.teleport.cancelOnMove);
        teleport.put("requestSound", config.teleport.requestSound);
        root.put("teleport", teleport);
        LinkedHashMap<String, Object> back = new LinkedHashMap<>();
        back.put("enabled", config.back.enabled);
        back.put("deleteAfterTeleport", config.back.deleteAfterTeleport);
        back.put("deathExpireSeconds", config.back.deathExpireSeconds);
        back.put("delay", config.back.delay);
        root.put("back", back);
        LinkedHashMap<String, Object> home = new LinkedHashMap<>();
        home.put("enabled", config.home.enabled);
        home.put("playerMaximum", config.home.playerMaximum);
        home.put("deleteInvalid", config.home.deleteInvalid);
        home.put("delay", config.home.delay);
        root.put("home", home);
        LinkedHashMap<String, Object> tpaSection = new LinkedHashMap<>();
        tpaSection.put("enabled", config.tpa.enabled);
        tpaSection.put("delay", config.tpa.delay);
        tpaSection.put("requestExpireReminder", config.tpa.requestExpireReminder);
        root.put("tpa", tpaSection);
        LinkedHashMap<String, Object> warp = new LinkedHashMap<>();
        warp.put("enabled", config.warp.enabled);
        warp.put("deleteInvalid", config.warp.deleteInvalid);
        warp.put("delay", config.warp.delay);
        root.put("warp", warp);
        LinkedHashMap<String, Object> spawn = new LinkedHashMap<>();
        spawn.put("enabled", config.spawn.enabled);
        spawn.put("world_id", config.spawn.world_id);
        spawn.put("delay", config.spawn.delay);
        root.put("spawn", spawn);
        LinkedHashMap<String, Object> rtp = new LinkedHashMap<>();
        rtp.put("enabled", config.rtp.enabled);
        rtp.put("minRange", config.rtp.minRange);
        rtp.put("maxRange", config.rtp.maxRange);
        rtp.put("cooldownEnabled", config.rtp.cooldownEnabled);
        rtp.put("cooldownSeconds", config.rtp.cooldownSeconds);
        rtp.put("maxConcurrentLoads", config.rtp.maxConcurrentLoads);
        rtp.put("searchDeadlineSeconds", config.rtp.searchDeadlineSeconds);
        rtp.put("pipelineDepth", config.rtp.pipelineDepth);
        rtp.put("chunkLoadTimeoutSeconds", config.rtp.chunkLoadTimeoutSeconds);
        rtp.put("attemptsPerTick", config.rtp.attemptsPerTick);
        rtp.put("borderMargin", config.rtp.borderMargin);
        rtp.put("biomePrefilter", config.rtp.biomePrefilter);
        rtp.put("heightPrefilter", config.rtp.heightPrefilter);
        rtp.put("worlds", config.rtp.worlds);
        rtp.put("biomeBlacklist", config.rtp.biomeBlacklist);
        rtp.put("floorBlacklist", config.rtp.floorBlacklist);
        root.put("rtp", rtp);
        LinkedHashMap<String, Object> update = new LinkedHashMap<>();
        update.put("enabled", config.update.enabled);
        update.put("notifyOnJoin", config.update.notifyOnJoin);
        update.put("notifyOperatorsOnly", config.update.notifyOperatorsOnly);
        update.put("checkIntervalMinutes", config.update.checkIntervalMinutes);
        update.put("includePrerelease", config.update.includePrerelease);
        root.put("update", update);

        LinkedHashMap<String, Object> skin = new LinkedHashMap<>();
        skin.put("enabled", config.skin.enabled);
        skin.put("lookupOfflinePlayers", config.skin.lookupOfflinePlayers);
        skin.put("cacheSeconds", config.skin.cacheSeconds);
        root.put("skin", skin);
        StringWriter yamlWriter = new StringWriter();
        yaml.dump(root, yamlWriter);
        return yamlWriter.toString();
    }

    /**
     * Write text to {@code target} without ever leaving a half-written file behind: content goes
     * to {@code .tmp}, the existing file is preserved as {@code .bak}, then the temporary file is
     * moved into place atomically (falling back to a plain move when the file system cannot).
     */
    private static void writeAtomically(Path target, String content) throws Exception {
        Path temporary = target.resolveSibling(target.getFileName() + ".tmp");
        try (Writer writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
            writer.write(content);
            writer.flush();
        }
        if (Files.exists(target)) {
            try {
                Files.copy(
                        target,
                        target.resolveSibling(target.getFileName() + ".bak"),
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (Exception exception) {
                Constants.LOGGER.warn("Could not write config backup: {}", exception.toString());
            }
        }
        try {
            Files.move(
                    temporary, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException exception) {
            Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static final String SECTION_TELEPORT = "teleport";
    private static final String SECTION_BACK = "back";
    private static final String SECTION_HOME = "home";
    private static final String SECTION_TPA = "tpa";
    private static final String SECTION_WARP = "warp";
    private static final String SECTION_SPAWN = "spawn";
    private static final String SECTION_RTP = "rtp";
    private static final String SECTION_UPDATE = "update";
    private static final String SECTION_SKIN = "skin";

    /**
     * Comment rules keyed by YAML path: "section" for a top-level key, "section.key" for a key
     * inside one section, and "key" for a key that is not part of any section.
     *
     * <p>The generated file repeats {@code enabled} and {@code delay} in almost every section, so
     * matching on the line prefix alone cannot work: {@code "  enabled:"} used to give the update
     * and skin switches the comment "whether to enable this command", and {@code "  delay:"} told
     * the global {@code teleport.delay} to "follow the global teleport.delay". Each rule therefore
     * only applies while the parser is inside its own section.
     */
    private static final String[][] COMMENT_RULES = {
        {"language", "# 语言设置：内置中文 zh_cn、英文 en_us；其他值会读取 lang/<语言名>.json"},
        {
            SECTION_TELEPORT,
            "# 全局传送配置：等待时间与移动取消对本模组所有传送方式生效，各命令段的 delay 填 -1 即跟随这里的值"
        },
        {SECTION_BACK, "# /back 命令配置"},
        {SECTION_HOME, "# /home 命令配置"},
        {SECTION_TPA, "# /tpa 命令配置"},
        {SECTION_WARP, "# /warp 命令配置"},
        {SECTION_SPAWN, "# /spawn 命令配置"},
        {SECTION_RTP, "# /rtp 命令配置"},
        {SECTION_UPDATE, "# 更新检查配置：仅联网读取 Modrinth 公开版本列表，不上传任何数据"},
        {SECTION_SKIN, "# 皮肤配置：玩家头颅显示的皮肤，结果会缓存到本地磁盘"},
        // The global wait has no section above it to follow, so it must not mention -1.
        {
            SECTION_TELEPORT + ".delay",
            "  # 传送等待时间（秒），0 表示立即传送；各命令段填 -1 表示跟随此全局值"
        },
        {SECTION_TELEPORT + ".cancelOnMove", "  # 传送等待期间移动是否取消传送"},
        {
            SECTION_TELEPORT + ".requestSound",
            "  # 收到传送请求时是否给被请求的玩家播放提示音"
        },
        {SECTION_BACK + ".enabled", "  # 是否启用该命令"},
        {SECTION_BACK + ".deleteAfterTeleport", "  # 传送后是否删除死亡位置记录"},
        {SECTION_BACK + ".deathExpireSeconds", "  # 死亡位置记录保留秒数；0 表示永久保留"},
        {SECTION_BACK + ".delay", "  # 传送等待时间（秒）；-1 表示跟随全局 teleport.delay"},
        {SECTION_HOME + ".enabled", "  # 是否启用该命令"},
        {
            SECTION_HOME + ".playerMaximum",
            "  # 每位玩家最多可以设置的家的数量；0 表示禁止新增"
        },
        {SECTION_HOME + ".deleteInvalid", "  # 是否自动删除世界不存在的无效位置"},
        {SECTION_HOME + ".delay", "  # 传送等待时间（秒）；-1 表示跟随全局 teleport.delay"},
        {SECTION_TPA + ".enabled", "  # 是否启用该命令"},
        {SECTION_TPA + ".delay", "  # 传送等待时间（秒）；-1 表示跟随全局 teleport.delay"},
        {
            SECTION_TPA + ".requestExpireReminder",
            "  # 请求过期前多少秒提醒；请求固定 120 秒过期，0 表示不提醒"
        },
        {SECTION_WARP + ".enabled", "  # 是否启用该命令"},
        {SECTION_WARP + ".deleteInvalid", "  # 是否自动删除世界不存在的无效位置"},
        {SECTION_WARP + ".delay", "  # 传送等待时间（秒）；-1 表示跟随全局 teleport.delay"},
        {SECTION_SPAWN + ".enabled", "  # 是否启用该命令"},
        {SECTION_SPAWN + ".world_id", "  # 出生点所在世界的 ID，默认为主世界"},
        {SECTION_SPAWN + ".delay", "  # 传送等待时间（秒）；-1 表示跟随全局 teleport.delay"},
        {SECTION_RTP + ".enabled", "  # 是否启用该命令"},
        {SECTION_RTP + ".minRange", "  # 随机传送最小范围（方块）"},
        {SECTION_RTP + ".maxRange", "  # 随机传送最大范围（方块）"},
        {SECTION_RTP + ".cooldownEnabled", "  # 是否启用 RTP 请求冷却"},
        {SECTION_RTP + ".cooldownSeconds", "  # RTP 成功后的冷却时间（秒），0 表示不冷却"},
        {
            SECTION_RTP + ".maxConcurrentLoads",
            "  # 全服同时进行的 RTP 请求数量上限（1-10），满额时拒绝新请求"
        },
        {
            SECTION_RTP + ".searchDeadlineSeconds",
            "  # 单次随机传送最多搜索多少秒（5-120），到点仍无安全位置就提示失败"
        },
        {
            SECTION_RTP + ".pipelineDepth",
            "  # 同时生成中的候选位置数量（1-16），调大能更快找到落脚点，但更吃 CPU"
        },
        {
            SECTION_RTP + ".chunkLoadTimeoutSeconds",
            "  # 单个候选的区块加载等待上限（秒，1-30）；超时就换下一个候选"
        },
        {
            SECTION_RTP + ".attemptsPerTick",
            "  # 每个服务器 tick 最多补充多少个候选（1-32）"
        },
        {
            SECTION_RTP + ".borderMargin",
            "  # 候选位置距世界边界的最小距离（方块，0-10000），避免传送到边界外"
        },
        {
            SECTION_RTP + ".biomePrefilter",
            "  # 是否在加载区块前先用群系预筛掉黑名单群系（省 CPU）"
        },
        {
            SECTION_RTP + ".heightPrefilter",
            "  # 是否在加载区块前预估地表高度，低于海平面的列直接跳过"
        },
        {
            SECTION_RTP + ".worlds",
            "  # 允许随机传送的世界 ID 列表；留空表示所有世界都允许"
        },
        {
            SECTION_RTP + ".biomeBlacklist",
            "  # 禁用群系：支持完整 ID 和以 # 开头的标签（标签需加引号）"
        },
        {
            SECTION_RTP + ".floorBlacklist",
            "  # 危险方块：支持完整 ID 和标签；液体、基岩始终禁止"
        },

        // update and skin are not commands: their switch controls a feature, not a /command.
        {SECTION_UPDATE + ".enabled", "  # 是否启用更新检查"},
        {SECTION_UPDATE + ".notifyOnJoin", "  # 普通玩家进服时是否提示有新版本"},
        {SECTION_UPDATE + ".notifyOperatorsOnly", "  # 只向管理员提示新版本"},
        {
            SECTION_UPDATE + ".checkIntervalMinutes",
            "  # 自动检查间隔（分钟），0 表示不自动检查"
        },
        {
            SECTION_UPDATE + ".includePrerelease",
            "  # 是否把预发布版本也视为可更新版本"
        },
        {SECTION_SKIN + ".enabled", "  # 是否启用皮肤功能（关闭后所有头颅使用默认皮肤）"},
        {
            SECTION_SKIN + ".lookupOfflinePlayers",
            "  # 是否在 Mojang 查询离线玩家的皮肤（按名字查询，需要联网）"
        },
        {
            SECTION_SKIN + ".cacheSeconds",
            "  # 皮肤缓存保留时间（秒）；0 表示一直保留到缓存文件被删除"
        },
    };

    /** Paths of the layout last rendered by {@link #dumpLayout()}, or null when it has to be built. */
    private static Set<String> generatedLayout;

    /**
     * YAML paths the running layout defines, derived from the very text {@link #save()} writes:
     * {@code "section"} for a section header, {@code "section.key"} for a key inside one, and a
     * bare name for a top-level scalar.
     *
     * <p>Deriving instead of hand-listing removes the second source of truth: add or remove a field
     * in {@link #dumpLayout()} and the pruning of obsolete keys follows automatically, with no way
     * for the two to disagree and delete a key that was just written.
     */
    private static Set<String> knownPaths() {
        if (generatedLayout != null) return generatedLayout;
        Set<String> paths = new HashSet<>();
        paths.add(VERSION_KEY);
        String currentSection = "";
        for (String line : dumpLayout().split("\n", -1)) {
            int indent = indentOf(line);
            String body = line.substring(indent);
            if (body.isEmpty() || body.startsWith("#") || body.startsWith("-")) continue;
            int colon = body.indexOf(':');
            if (colon <= 0) continue;
            String key = body.substring(0, colon).trim();
            boolean hasValue = body.length() > colon + 1;
            if (indent == 0) {
                currentSection = hasValue ? "" : key;
                paths.add(key);
            } else if (indent == 2 && !currentSection.isEmpty()) {
                paths.add(currentSection + "." + key);
            }
        }
        generatedLayout = paths;
        return paths;
    }


    /**
     * Inserts the generated comments above the matching keys.
     *
     * <p>Each dumper line is classified before any rule is consulted: an unindented key such as
     * {@code skin:} switches the current section, a key indented by two spaces becomes the current
     * key of that section, and list items or deeper lines inherit the enclosing key. A rule fires
     * only when the resulting YAML path equals the rule's path, so a key name repeated in several
     * sections can no longer steal another section's comment.
     */
    private static String insertComments(String yaml) {
        StringBuilder result = new StringBuilder();
        String currentSection = "";
        String currentKey = "";
        String commentedPath = null;
        for (String line : yaml.split("\n", -1)) {
            int indent = 0;
            while (indent < line.length() && line.charAt(indent) == ' ') indent++;
            String body = line.substring(indent);
            String path = null;
            if (body.isEmpty() || body.startsWith("#")) {
                // Blank lines and comments carry no key of their own.
            } else if (body.startsWith("-")) {
                // List item: it belongs to the key the list is attached to.
                if (!currentKey.isEmpty()) path = currentSection + "." + currentKey;
            } else {
                int colon = body.indexOf(':');
                if (colon > 0) {
                    String key = body.substring(0, colon).trim();
                    boolean sectionHeader = body.length() == colon + 1;
                    if (indent == 0) {
                        if (sectionHeader) {
                            currentSection = key;
                            currentKey = "";
                        } else {
                            currentSection = "";
                            currentKey = key;
                        }
                        path = key;
                    } else if (indent == 2 && !currentSection.isEmpty()) {
                        currentKey = key;
                        path = currentSection + "." + key;
                    } else if (!currentKey.isEmpty()) {
                        path = currentSection + "." + currentKey;
                    }
                }
            }
            // A key gets its comment once: list items resolve to their parent key and must not
            // repeat it above every "- entry" line.
            if (path != null && !path.equals(commentedPath)) {
                for (String[] rule : COMMENT_RULES) {
                    if (rule[0].equals(path)) {
                        result.append(rule[1]).append('\n');
                        commentedPath = path;
                        break;
                    }
                }
            }
            result.append(line).append('\n');
        }
        String text = result.toString();
        while (text.endsWith("\n\n")) text = text.substring(0, text.length() - 1);
        return text;
    }

    /**
     * Current config layout version. Bump it whenever an existing key changes meaning or is removed,
     * so {@link #migrate(Path)} can rewrite old files instead of silently applying defaults.
     *
     * <p>Version history:
     * <ul>
     *   <li>1 - initial generated layout (pre-1.0.8 files carry no version marker)</li>
     *   <li>2 - 1.0.8: dropped the obsolete {@code storage} section and normalised the RTP range keys</li>
     *   <li>3 - 1.0.8: moved the wait and move-cancellation to the global {@code teleport} section</li>
     *   <li>4 - 1.0.8: RTP dropped the per-dimension overrides and five timing knobs in favour of
     *       the {@code worlds} whitelist</li>
     * </ul>
     */
    private static final int CONFIG_VERSION = 4;

    /** YAML key holding the layout version. Written by {@link #save()} and read by the migrator. */
    private static final String VERSION_KEY = "config_version";

    /**
     * Brings an older config file up to {@link #CONFIG_VERSION}.
     *
     * <p>User values are preserved: only structural problems are rewritten. The original file is
     * copied to a timestamped backup before anything is written, and the result is re-parsed before
     * it replaces the live file so a partial write cannot lose the user's settings.
     *
     * @return true when the file was rewritten, meaning the caller must reload it
     */
    private static boolean migrate(Path configFile) {
        try {
            Map<String, Object> data;
            try (InputStream is = new FileInputStream(configFile.toFile())) {
                data = new Yaml().load(is);
            }
            if (data == null) return false;

            int version = number(data, VERSION_KEY, 0, 0, Integer.MAX_VALUE);
            if (version >= CONFIG_VERSION) return false;

            Constants.LOGGER.info(
                    "Config layout version {} is older than {}; migrating.", version, CONFIG_VERSION);

            Path backup =
                    configFile.resolveSibling(
                            configFile.getFileName() + ".v" + version + ".bak");
            try {
                Files.copy(configFile, backup, StandardCopyOption.REPLACE_EXISTING);
                Constants.LOGGER.info("Config backup written to {}", backup.getFileName());
            } catch (Exception exception) {
                Constants.LOGGER.warn("Could not back up config before migration: {}", exception.toString());
            }

            // v1 -> v2: SQLite is the only storage backend now, so the whole section is obsolete and
            // leaving it behind would keep re-triggering the missing-key rewrite on every start.
            data.remove("storage");
            // v2 -> v3: the wait and the move-cancellation used to live in the tpa section only.
            // Lift the old values into the new global section so a server that tuned them keeps
            // its behaviour, then let the section fall back to the global value.
            if (version < 3) {
                Object rawTpa = data.get("tpa");
                if (rawTpa instanceof Map<?, ?> oldTpa) {
                    if (!data.containsKey("teleport")) data.put("teleport", new LinkedHashMap<>());
                    Object rawTeleport = data.get("teleport");
                    if (rawTeleport instanceof Map<?, ?> readOnlyTeleport) {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> teleportSection = (Map<String, Object>) readOnlyTeleport;
                        if (oldTpa.get("delay") instanceof Number oldDelay) {
                            teleportSection.putIfAbsent("delay", oldDelay.intValue());
                        }
                        if (oldTpa.get("cancelOnMove") instanceof Boolean oldCancel) {
                            teleportSection.putIfAbsent("cancelOnMove", oldCancel);
                        }
                        teleportSection.putIfAbsent("requestSound", Boolean.TRUE);
                    }
                }
            }
            // v3 -> v4: the RTP search no longer reads per-dimension overrides nor the five timing
            // knobs, so they are dropped instead of lingering as obsolete keys. The whitelist that
            // replaced them is written with its default so the new key exists from the first start.
            if (version < 4) {
                Object rawRtp = data.get("rtp");
                if (rawRtp instanceof Map<?, ?> readOnlyRtp) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> rtpSection = (Map<String, Object>) readOnlyRtp;
                    rtpSection.remove("dimensions");
                    rtpSection.remove("failureCooldownSeconds");
                    rtpSection.remove("maxAttempts");
                    rtpSection.remove("timeoutSeconds");
                    rtpSection.remove("loadTimeoutSeconds");
                    rtpSection.remove("invulnerabilityTicks");
                    rtpSection.putIfAbsent("worlds", new ArrayList<>(List.of("minecraft:overworld")));
                }
            }
            data.put(VERSION_KEY, CONFIG_VERSION);

            // Round-trip through the dumper and re-parse before replacing the live file.
            DumperOptions options = new DumperOptions();
            options.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
            options.setIndent(2);
            options.setPrettyFlow(true);
            String rendered = new Yaml(options).dump(data);
            Map<String, Object> verify = new Yaml().load(rendered);
            if (verify == null || number(verify, VERSION_KEY, -1, -1, Integer.MAX_VALUE) != CONFIG_VERSION) {
                Constants.LOGGER.error("Config migration produced an unreadable file; keeping the original.");
                return false;
            }
            writeAtomically(configFile, rendered);
            Constants.LOGGER.info("Config migrated to layout version {}.", CONFIG_VERSION);
            return true;
        } catch (Exception exception) {
            Constants.LOGGER.error("Config migration failed, keeping the existing file: ", exception);
            return false;
        }
    }

    private static boolean hasMissingConfig(Path configFile) throws Exception {
        try (InputStream is = new FileInputStream(configFile.toFile())) {
            Yaml yaml = new Yaml();
            Map<String, Object> data = yaml.load(is);
            if (data == null) return true;
            // SQLite is now the only backend. Rewrite old configs once to
            // remove the obsolete storage.backend section. Also inspect nested
            // keys so incremental upgrades really add newly introduced options.
            return data.containsKey("storage")
                    || !hasKeys(data, "teleport", "delay", "cancelOnMove", "requestSound")
                    || !hasKeys(
                            data,
                            "back",
                            "enabled",
                            "deleteAfterTeleport",
                            "deathExpireSeconds",
                            "delay")
                    || !hasKeys(data, "home", "enabled", "playerMaximum", "deleteInvalid", "delay")
                    || !hasKeys(data, "tpa", "enabled", "delay", "requestExpireReminder")
                    || !hasKeys(data, "warp", "enabled", "deleteInvalid", "delay")
                    || !hasKeys(data, "spawn", "enabled", "world_id", "delay")
                    || !hasKeys(
                            data,
                            "rtp",
                            "enabled",
                            "minRange",
                            "maxRange",
                            "cooldownEnabled",
                            "cooldownSeconds",
                            "maxConcurrentLoads",
                            "searchDeadlineSeconds",
                            "pipelineDepth",
                            "chunkLoadTimeoutSeconds",
                            "attemptsPerTick",
                            "borderMargin",
                            "biomePrefilter",
                            "heightPrefilter",
                            "worlds",
                            "biomeBlacklist",
                            "floorBlacklist")
                    || !hasKeys(
                            data,
                            "update",
                            "enabled",
                            "notifyOnJoin",
                            "notifyOperatorsOnly",
                            "checkIntervalMinutes",
                            "includePrerelease")
                    || !hasKeys(
                            data,
                            "skin",
                            "enabled",
                            "lookupOfflinePlayers",
                            "cacheSeconds");
        }
    }

    /**
     * Comment texts that earlier versions generated for the keys annotated in this class.
     *
     * <p>A legacy text is rewritten only when it sits directly above the key it describes, so a
     * hand-written comment that happens to quote the same sentence survives. The entries carry no
     * indentation because both sides of the comparison are trimmed.
     */
    private static final String[] LEGACY_COMMENTS = {
        "# 语言设置，可选值：zh_cn、en_us",
        "# 全局传送配置：以下等待时间与移动取消对本模组所有传送方式生效",
        "# 传送等待时间（秒），0 表示立即传送",
        "# 传送等待时间（秒），0 表示立即传送；此处填 -1 表示跟随全局 teleport.delay",
        "# 是否启用该命令",
        "# 玩家进服时是否提示有新版本",
        "# 只向管理员提示新版本",
        "# 是否启用更新检查（关闭后完全不发起网络请求）",
        "# 是否启用更新检查",
        "# 普通玩家进服时是否提示有新版本（默认关闭，只提示管理员）；管理员提示不受此开关影响",
        "# 只向管理员提示新版本；为 false 时按上面的 notifyOnJoin 提示普通玩家",
        "# RTP 成功后的冷却秒数，0 表示成功后不冷却；保留旧配置值",
        "# RTP 请求冷却秒数，0 表示不冷却",
        "# 全服 RTP 请求并发上限（1-8），默认 2；满额直接拒绝，提高会增加内存压力",
        "# 全服 RTP 区块加载并发上限（1-8），默认 1；提高会增加内存压力",
        "# 全服同时进行的 RTP 请求数量上限（1-8），满额时拒绝新请求",
        "# 每个请求最多尝试的随机列数（1-100），默认 10",
        "# 请求总超时秒数（1-120），默认 15；超时不会继续传送",
        "# 单次区块加载超时秒数（1-30），默认 5；旧任务收尾后才允许重试",
        "# 传送后普通伤害保护 tick 数（0-1200），默认 60；不拦截绕过无敌的伤害"
    };

    /**
     * Brings the generated comments of an existing config file up to date.
     *
     * <p>Only comment lines are touched, so keys keep their order and their values. A comment the
     * current rules would generate is left alone, a comment known to come from an earlier version
     * is rewritten in place, a missing one is inserted above its key, and a comment this class
     * never wrote is preserved because it belongs to the user. A second run finds nothing left to
     * change, so the file is rewritten only when a line actually differs.
     */
    private static void refreshComments() throws Exception {
        String original = Files.readString(CONFIG_FILE, StandardCharsets.UTF_8);
        String[] lines = original.split("\n", -1);
        List<String> refreshed = new ArrayList<>(lines.length + 16);
        String currentSection = "";
        for (String line : lines) {
            int indent = 0;
            while (indent < line.length() && line.charAt(indent) == ' ') indent++;
            String body = line.substring(indent);
            String path = null;
            if (!body.isEmpty() && !body.startsWith("#") && !body.startsWith("-")) {
                int colon = body.indexOf(':');
                if (colon > 0) {
                    String key = body.substring(0, colon).trim();
                    if (indent == 0) {
                        // "name:" opens a section, "name: value" is a top-level key.
                        currentSection = body.length() == colon + 1 ? key : "";
                        path = key;
                    } else if (indent == 2 && !currentSection.isEmpty()) {
                        path = currentSection + "." + key;
                    }
                }
            }
            String comment = path == null ? null : commentFor(path);
            if (comment == null) {
                refreshed.add(line);
                continue;
            }
            String above = refreshed.isEmpty() ? null : refreshed.get(refreshed.size() - 1).trim();
            boolean commentAbove = above != null && above.startsWith("#");
            if (commentAbove && above.equals(comment.trim())) {
                refreshed.add(line);
            } else if (commentAbove && isLegacyComment(above)) {
                refreshed.set(refreshed.size() - 1, comment);
                refreshed.add(line);
            } else if (!commentAbove) {
                refreshed.add(comment);
                refreshed.add(line);
            } else {
                refreshed.add(line);
            }
        }
        String text = String.join("\n", refreshed);
        if (!text.equals(original)) writeAtomically(CONFIG_FILE, text);
    }

    private static String commentFor(String path) {
        for (String[] rule : COMMENT_RULES) {
            if (rule[0].equals(path)) return rule[1];
        }
        return null;
    }

    private static boolean isLegacyComment(String text) {
        for (String legacy : LEGACY_COMMENTS) {
            if (legacy.equals(text)) return true;
        }
        return false;
    }

    /**
     * Removes every key the current layout no longer defines, together with the comment lines
     * directly above it, and writes the file back when anything was dropped.
     *
     * <p>A key is stale when its YAML path is missing from {@link #knownPaths()}, which is rendered
     * from the same map {@link #save()} writes, so removing a field there is all it takes. A whole
     * section is stale when its header path is missing, and then everything under it goes as well,
     * no matter how deeply it is nested. Comments are treated as part of the key they describe: the
     * contiguous run of {@code #} lines right above a removed key is removed too, so no orphaned
     * explanation is left behind. List items follow their parent key and are never judged alone.
     *
     * @return true when the file was rewritten, meaning the caller must reload it
     */
    private static boolean pruneStaleKeys() throws Exception {
        String original = Files.readString(CONFIG_FILE, StandardCharsets.UTF_8);
        Set<String> known = knownPaths();
        String[] lines = original.split("\n", -1);
        boolean[] dropped = new boolean[lines.length];
        List<String> removed = new ArrayList<>();
        String currentSection = "";
        // Indent of the last key that was dropped without a value; deeper lines belong to it.
        int staleIndent = -1;
        for (int index = 0; index < lines.length; index++) {
            String line = lines[index];
            int indent = indentOf(line);
            String body = line.substring(indent);
            if (body.isEmpty() || body.startsWith("#")) continue;
            if (staleIndent >= 0) {
                if (indent > staleIndent) {
                    dropped[index] = true;
                    continue;
                }
                staleIndent = -1;
            }
            if (body.startsWith("-")) continue;
            int colon = body.indexOf(':');
            if (colon <= 0) continue;
            String key = body.substring(0, colon).trim();
            boolean hasValue = body.length() > colon + 1;
            if (indent == 0) {
                currentSection = hasValue ? "" : key;
                if (!known.contains(key)) {
                    dropped[index] = true;
                    removed.add(key);
                    staleIndent = 0;
                }
                continue;
            }
            if (indent != 2 || currentSection.isEmpty()) continue;
            String path = currentSection + "." + key;
            if (!known.contains(path)) {
                dropped[index] = true;
                removed.add(path);
                staleIndent = 2;
            }
        }
        if (removed.isEmpty()) return false;
        // A comment block belongs to the key below it, so pull the contiguous # lines in as well.
        for (int index = 0; index < lines.length; index++) {
            if (!dropped[index]) continue;
            int above = index - 1;
            while (above >= 0 && lines[above].trim().startsWith("#")) {
                dropped[above] = true;
                above--;
            }
        }
        List<String> kept = new ArrayList<>(lines.length);
        for (int index = 0; index < lines.length; index++) {
            if (!dropped[index]) kept.add(lines[index]);
        }
        String text = String.join("\n", kept);
        if (text.equals(original)) return false;
        writeAtomically(CONFIG_FILE, text);
        Constants.LOGGER.info(
                "Removed {} obsolete config key(s) and their comments: {}", removed.size(), removed);
        return true;
    }

    private static int indentOf(String line) {
        int indent = 0;
        while (indent < line.length() && line.charAt(indent) == ' ') indent++;
        return indent;
    }

    private static void reloadConfig() throws Exception {
        try (InputStream is = new FileInputStream(CONFIG_FILE.toFile())) {
            Map<String, Object> data = new Yaml().load(is);
            if (data != null) CONFIG = fromMap(data);
        }
    }

    private static boolean hasKeys(Map<String, Object> root, String section, String... keys) {
        Object value = root.get(section);
        if (!(value instanceof Map<?, ?> map)) {
            return false;
        }
        for (String key : keys) {
            if (!map.containsKey(key)) {
                return false;
            }
        }
        return true;
    }

    private static ModConfig fromMap(Map<String, Object> data) {
        ModConfig config = new ModConfig();
        config.language = str(data, "language", config.language);
        Map<?, ?> teleportSection = section(data, "teleport");
        if (teleportSection != null) {
            config.teleport.delay =
                    number(teleportSection, "delay", config.teleport.delay, 0, 300);
            config.teleport.cancelOnMove =
                    bool(teleportSection, "cancelOnMove", config.teleport.cancelOnMove);
            config.teleport.requestSound =
                    bool(teleportSection, "requestSound", config.teleport.requestSound);
        }
        Map<?, ?> backSection = section(data, "back");
        if (backSection != null) {
            config.back.enabled = bool(backSection, "enabled", config.back.enabled);
            config.back.deleteAfterTeleport =
                    bool(backSection, "deleteAfterTeleport", config.back.deleteAfterTeleport);
            config.back.deathExpireSeconds =
                    number(
                            backSection,
                            "deathExpireSeconds",
                            config.back.deathExpireSeconds,
                            0,
                            365 * 24 * 60 * 60);
            config.back.delay = number(backSection, "delay", config.back.delay, -1, 300);
        }
        Map<?, ?> homeSection = section(data, "home");
        if (homeSection != null) {
            config.home.enabled = bool(homeSection, "enabled", config.home.enabled);
            config.home.playerMaximum = number(homeSection, "playerMaximum", config.home.playerMaximum, 0, Integer.MAX_VALUE);
            config.home.deleteInvalid = bool(homeSection, "deleteInvalid", config.home.deleteInvalid);
            config.home.delay = number(homeSection, "delay", config.home.delay, -1, 300);
        }
        Map<?, ?> tpaSection = section(data, "tpa");
        if (tpaSection != null) {
            config.tpa.enabled = bool(tpaSection, "enabled", config.tpa.enabled);
            config.tpa.delay = number(tpaSection, "delay", config.tpa.delay, -1, 300);
            config.tpa.requestExpireReminder =
                    number(tpaSection, "requestExpireReminder", config.tpa.requestExpireReminder, 0, 120);
        }
        Map<?, ?> warpSection = section(data, "warp");
        if (warpSection != null) {
            config.warp.enabled = bool(warpSection, "enabled", config.warp.enabled);
            config.warp.deleteInvalid = bool(warpSection, "deleteInvalid", config.warp.deleteInvalid);
            config.warp.delay = number(warpSection, "delay", config.warp.delay, -1, 300);
        }
        Map<?, ?> spawnSection = section(data, "spawn");
        if (spawnSection != null) {
            config.spawn.enabled = bool(spawnSection, "enabled", config.spawn.enabled);
            config.spawn.world_id = str(spawnSection, "world_id", config.spawn.world_id);
            config.spawn.delay = number(spawnSection, "delay", config.spawn.delay, -1, 300);
        }
        Map<?, ?> rtpSection = section(data, "rtp");
        if (rtpSection != null) {
            config.rtp.enabled = bool(rtpSection, "enabled", config.rtp.enabled);
            config.rtp.minRange = number(rtpSection, "minRange", config.rtp.minRange, 0, 29_999_984);
            config.rtp.maxRange = number(rtpSection, "maxRange", config.rtp.maxRange, 0, 29_999_984);
            config.rtp.cooldownEnabled = bool(rtpSection, "cooldownEnabled", config.rtp.cooldownEnabled);
            if (rtpSection.containsKey("cooldownSeconds"))
                config.rtp.cooldownSeconds =
                        Math.max(0, ((Number) rtpSection.get("cooldownSeconds")).intValue());
            config.rtp.maxConcurrentLoads = number(rtpSection, "maxConcurrentLoads", 10, 1, 10);
            config.rtp.searchDeadlineSeconds =
                    number(
                            rtpSection,
                            "searchDeadlineSeconds",
                            config.rtp.searchDeadlineSeconds,
                            5,
                            120);
            config.rtp.pipelineDepth =
                    number(rtpSection, "pipelineDepth", config.rtp.pipelineDepth, 1, 16);
            config.rtp.chunkLoadTimeoutSeconds =
                    number(
                            rtpSection,
                            "chunkLoadTimeoutSeconds",
                            config.rtp.chunkLoadTimeoutSeconds,
                            1,
                            30);
            config.rtp.attemptsPerTick =
                    number(rtpSection, "attemptsPerTick", config.rtp.attemptsPerTick, 1, 32);
            config.rtp.borderMargin =
                    number(rtpSection, "borderMargin", config.rtp.borderMargin, 0, 10000);
            config.rtp.biomePrefilter =
                    bool(rtpSection, "biomePrefilter", config.rtp.biomePrefilter);
            config.rtp.heightPrefilter =
                    bool(rtpSection, "heightPrefilter", config.rtp.heightPrefilter);
            config.rtp.worlds = strings(rtpSection.get("worlds"), config.rtp.worlds);
            config.rtp.biomeBlacklist =
                    strings(rtpSection.get("biomeBlacklist"), config.rtp.biomeBlacklist);
            config.rtp.floorBlacklist =
                    strings(rtpSection.get("floorBlacklist"), config.rtp.floorBlacklist);
        }
        Map<?, ?> skinSection = section(data, "skin");
        if (skinSection != null) {
            config.skin.enabled = bool(skinSection, "enabled", config.skin.enabled);
            config.skin.lookupOfflinePlayers =
                    bool(skinSection, "lookupOfflinePlayers", config.skin.lookupOfflinePlayers);
            config.skin.cacheSeconds =
                    number(skinSection, "cacheSeconds", config.skin.cacheSeconds, 0, 31536000);
        }
        Map<?, ?> updateSection = section(data, "update");
        if (updateSection != null) {
            config.update.enabled = bool(updateSection, "enabled", config.update.enabled);
            config.update.notifyOnJoin =
                    bool(updateSection, "notifyOnJoin", config.update.notifyOnJoin);
            config.update.notifyOperatorsOnly =
                    bool(
                            updateSection,
                            "notifyOperatorsOnly",
                            config.update.notifyOperatorsOnly);
            config.update.checkIntervalMinutes =
                    number(
                            updateSection,
                            "checkIntervalMinutes",
                            config.update.checkIntervalMinutes,
                            0,
                            7 * 24 * 60);
            config.update.includePrerelease =
                    bool(updateSection, "includePrerelease", config.update.includePrerelease);
        }
        if (config.language == null || config.language.isBlank()) {
            Constants.LOGGER.warn("language cannot be empty; using zh_cn.");
            config.language = "zh_cn";
        }
        if (config.spawn.world_id == null || config.spawn.world_id.isBlank()) {
            Constants.LOGGER.warn("spawn.world_id cannot be empty; using minecraft:overworld.");
            config.spawn.world_id = "minecraft:overworld";
        }
        if (config.home.playerMaximum < 0) {
            Constants.LOGGER.warn("home.playerMaximum cannot be negative; using 0.");
            config.home.playerMaximum = 0;
        }
        if (config.teleport.delay < 0) {
            Constants.LOGGER.warn("teleport.delay cannot be negative; using 0.");
            config.teleport.delay = 0;
        }
        if (config.tpa.requestExpireReminder < 0) {
            Constants.LOGGER.warn("tpa.requestExpireReminder cannot be negative; using 0.");
            config.tpa.requestExpireReminder = 0;
        } else if (config.tpa.requestExpireReminder > 120) {
            Constants.LOGGER.warn(
                    "tpa.requestExpireReminder cannot exceed the 120-second request lifetime; using"
                            + " 120.");
            config.tpa.requestExpireReminder = 120;
        }

        final int worldBorderLimit = 29_999_984;
        if (config.rtp.minRange < 0) {
            Constants.LOGGER.warn("rtp.minRange cannot be negative; using 0.");
            config.rtp.minRange = 0;
        }
        if (config.rtp.minRange > worldBorderLimit) {
            Constants.LOGGER.warn(
                    "rtp.minRange exceeds the world border; using {}.", worldBorderLimit);
            config.rtp.minRange = worldBorderLimit;
        }
        if (config.rtp.maxRange < config.rtp.minRange) {
            Constants.LOGGER.warn(
                    "rtp.maxRange cannot be less than rtp.minRange; using {}.",
                    config.rtp.minRange);
            config.rtp.maxRange = config.rtp.minRange;
        }
        if (config.rtp.maxRange > worldBorderLimit) {
            Constants.LOGGER.warn(
                    "rtp.maxRange exceeds the world border; using {}.", worldBorderLimit);
            config.rtp.maxRange = worldBorderLimit;
        }
        // A candidate still has to survive the prefilter inside the loading timeout, so a deadline
        // shorter than a couple of loads would fail every request on a slow server.
        long minimumDeadline = 2L * config.rtp.chunkLoadTimeoutSeconds;
        if (config.rtp.searchDeadlineSeconds < minimumDeadline) {
            Constants.LOGGER.warn(
                    "rtp.searchDeadlineSeconds is shorter than two chunk loads; using {}.",
                    minimumDeadline);
            config.rtp.searchDeadlineSeconds = (int) minimumDeadline;
        }
        return config;
    }

    private static Map<?, ?> section(Map<?, ?> root, String key) {
        Object value = root.get(key);
        if (value == null) return null;
        if (value instanceof Map<?, ?> map) return new SectionMap(key, map);
        Constants.LOGGER.warn("Config key '{}' must be a section; keeping defaults.", key);
        return null;
    }

    private static boolean bool(Map<?, ?> map, String key, boolean fallback) {
        Object value = map.get(key);
        if (value instanceof Boolean bool) return bool;
        if (value == null) return fallback;
        Constants.LOGGER.warn("Config key '{}.{}' is not a boolean ({}); using {}.",
                keyOf(map), key, value.getClass().getSimpleName(), fallback);
        return fallback;
    }

    private static String str(Map<?, ?> map, String key, String fallback) {
        Object value = map.get(key);
        if (value instanceof String text && !text.isBlank()) return text;
        if (value == null) return fallback;
        Constants.LOGGER.warn("Config key '{}.{}' is not a non-empty string ({}); using {}.",
                keyOf(map), key, value.getClass().getSimpleName(), fallback);
        return fallback;
    }

    private static int number(Map<?, ?> map, String key, int fallback, int min, int max) {
        Object value = map.get(key);
        if (value instanceof Number number) {
            if (number.doubleValue() != number.longValue()) {
                Constants.LOGGER.warn("Config key '{}.{}' must be an integer ({}); using {}.",
                        keyOf(map), key, number, fallback);
                return fallback;
            }
            long bounded = Math.max(min, Math.min(max, number.longValue()));
            if (bounded != number.longValue()) {
                Constants.LOGGER.warn("Config key '{}.{}' is out of range ({}); using {}.",
                        keyOf(map), key, number, bounded);
            }
            return (int) bounded;
        }
        if (value == null) return fallback;
        Constants.LOGGER.warn("Config key '{}.{}' is not a number ({}); using {}.",
                keyOf(map), key, value.getClass().getSimpleName(), fallback);
        return fallback;
    }

    private static String keyOf(Map<?, ?> map) {
        return map instanceof SectionMap section ? section.name : "?";
    }

    /** Map wrapper that remembers which top-level section it belongs to, for log messages. */
    private static final class SectionMap extends LinkedHashMap<String, Object> {
        final String name;

        SectionMap(String name, Map<?, ?> source) {
            source.forEach((key, value) -> put(String.valueOf(key), value));
            this.name = name;
        }
    }

    private static List<String> strings(Object raw, List<String> fallback) {
        if (!(raw instanceof List<?> list)) return new ArrayList<>(fallback);
        List<String> result = new ArrayList<>();
        for (Object item : list)
            if (item instanceof String text && !text.isBlank()) result.add(text);
        return result;
    }
}