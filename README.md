# Teleport Player Assist (TPA) <img alt="TPA Logo" src="common/src/main/resources/assets/teleportplayerassist/icon.png" width="30"/>

> **[中文文档](https://github.com/Tinmoli/TeleportPlayerAssist/blob/main/README_CN.md)** | Click here for Chinese documentation

A Minecraft server-side mod that adds various teleportation-related commands, including /home, /tpa, /back, /rtp, and more.

Current version: **1.0.9**

Project URL: [https://github.com/Tinmoli/TeleportPlayerAssist](https://github.com/Tinmoli/TeleportPlayerAssist)

[Changelog](https://github.com/Tinmoli/TeleportPlayerAssist/blob/main/CHANGELOG.md)

## Supported Platforms

| Platform | Supported Version |
|----------|-------------------|
| Fabric | 1.20.1, 1.21, 1.21.1, 1.21.11, 26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4, 26.4.1 |
| Quilt | 1.20.1, 1.21, 1.21.1, 1.21.11, 26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4, 26.4.1 |
| NeoForge | 1.21, 1.21.1, 1.21.11, 26.1, 26.1.1, 26.1.2, 26.2, 26.3 |
| Forge | 1.20.1, 1.21, 1.21.1, 1.21.11, 26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4, 26.4.1 |

## Dependencies

- Fabric Loader, Quilt Loader, NeoForge or Forge (use the minimum version declared by each version-specific JAR)
- One of the Minecraft versions listed above
- Java 17 for 1.20.1, Java 21 for 1.21, 1.21.1 and 1.21.11, or Java 25 for the 26.x series

## Available Commands

- `/tpals` - Display all available commands (also works in the server console, where player-only commands are marked as such)
- `/spawn [<disableSafetyCheck>]` - Teleport to the Overworld spawn point. Use `true` to skip safety checks
- `/back [<disableSafetyCheck>]` - Teleport to your last death location. Use `true` to skip safety checks
- `/sethome <name>` - Set a home location
- `/home [<name>]` - Teleport to a home. Omit name to go to the default home
- `/delhome <name>` - Delete a home
- `/renamehome <name> <newName>` - Rename a home
- `/defaulthome <name>` - Set the default home
- `/homes` - View all homes and choose icons from all vanilla items in the GUI
- `/warp <name>` - Teleport to a public warp
- `/warps` - View all public warps; operators can customize warp icons in the GUI
- `/setwarp <name>` - Set a public warp (requires operator permissions)
- `/delwarp <name>` - Delete a public warp (requires operator permissions)
- `/renamewarp <name> <newName>` - Rename a public warp (requires operator permissions)
- `/tpa <player>` - Send a teleport request to a player
- `/tpahere <player>` - Request a player to teleport to you
- `/tpaaccept <player>` - Accept a teleport request
- `/tpadeny <player>` - Deny a teleport request
- `/rtp [<dimension>]` - Randomly teleport to a safe spot in the current or the given world; only worlds allowed by the rtp.worlds whitelist are available
- `/tpastorage json-to-sqlite` - Import legacy JSON into SQLite and automatically reload it (requires administrator permissions; works in the server console)
- `/tpareload` - Reload configuration, SQLite data, and bundled language files (requires administrator permissions; works in the server console)
- `/tpaupdate` - Check for an update once, immediately (requires administrator permissions; only shown when `update.enabled` is true; manual checks have no cooldown; the passive check runs once at server startup when enabled; works in the server console too; in game the result is a colored multi-line card with clickable Modrinth and GitHub links, and in the console the same card is written to the server log)

<br>

## Configuration

Configuration file is located at `config/tpa/config.yml`. Each option includes comments for easy customization:

```yaml
# TPA Configuration File
# Run /tpareload after editing, or restart the server

config_version: 4
# Language: zh_cn and en_us are bundled; any other value reads lang/<language>.json
language: en_us
# Global teleport settings: both the delay and the move-cancel apply to every teleport mode; a per-command delay of -1 follows this section
teleport:
  # Teleport delay in seconds, 0 for instant teleport; set a command section to -1 to follow this global value
  delay: 3
  # Whether moving cancels a pending teleport
  cancelOnMove: true
  # Whether to play a sound to the requested player on a teleport request
  requestSound: true
# /back command configuration
back:
  # Whether to enable this command
  enabled: true
  # Whether to delete the death location record after teleporting
  deleteAfterTeleport: false
  # Seconds to keep a death location record; 0 keeps it forever
  deathExpireSeconds: 0
  # Teleport delay in seconds; -1 follows the global teleport.delay
  delay: -1
# /home command configuration
home:
  # Whether to enable this command
  enabled: true
  # Maximum number of homes per player; 0 forbids new homes
  playerMaximum: 20
  # Whether to auto-delete invalid locations whose world no longer exists
  deleteInvalid: false
  # Teleport delay in seconds; -1 follows the global teleport.delay
  delay: -1
# /tpa command configuration
tpa:
  # Whether to enable this command
  enabled: true
  # Teleport delay in seconds; -1 follows the global teleport.delay
  delay: -1
  # Seconds before expiration to remind; requests always expire after 120 seconds, 0 disables the reminder
  requestExpireReminder: 30
# /warp command configuration
warp:
  # Whether to enable this command
  enabled: true
  # Whether to auto-delete invalid locations whose world no longer exists
  deleteInvalid: false
  # Teleport delay in seconds; -1 follows the global teleport.delay
  delay: -1
# /spawn command configuration
spawn:
  # Whether to enable this command
  enabled: true
  # World ID of the spawn point, defaults to the Overworld
  world_id: minecraft:overworld
  # Teleport delay in seconds; -1 follows the global teleport.delay
  delay: -1
# /rtp command configuration
rtp:
  # Whether to enable this command
  enabled: true
  # Minimum random teleport range in blocks
  minRange: 1000
  # Maximum random teleport range in blocks
  maxRange: 2000
  # Whether to enable the RTP cooldown
  cooldownEnabled: true
  # Cooldown after a successful RTP, in seconds; 0 disables it
  cooldownSeconds: 30
  # Server-wide limit of concurrent RTP requests (1-10); new requests are rejected when it is full
  maxConcurrentLoads: 10
  # Seconds one search may keep trying (5-120) before it reports failure
  searchDeadlineSeconds: 15
  # Candidates generated at once (1-16); higher finds a spot faster and costs more CPU
  pipelineDepth: 6
  # Seconds one candidate may take to load (1-30) before the next one is tried
  chunkLoadTimeoutSeconds: 5
  # Candidates queued per server tick (1-32)
  attemptsPerTick: 8
  # Minimum distance from the world border in blocks (0-10000)
  borderMargin: 16
  # Reject blacklisted biomes before their chunk is requested
  biomePrefilter: true
  # Reject columns at or below sea level before their chunk is requested
  heightPrefilter: true
  # World IDs allowed to use random teleport; an empty list allows every world
  worlds:
  - minecraft:overworld
  # Blocked biomes: full IDs or tags starting with # (quote the tags)
  biomeBlacklist: ['#minecraft:is_ocean', '#minecraft:is_river']
  # Dangerous blocks: full IDs or tags; fluids and bedrock are always rejected
  floorBlacklist: [minecraft:lava, minecraft:water, minecraft:magma_block, minecraft:powder_snow, '#minecraft:leaves', minecraft:cactus, minecraft:fire, minecraft:soul_fire, minecraft:sweet_berry_bush, minecraft:cobweb, minecraft:campfire, minecraft:soul_campfire, minecraft:pointed_dripstone, minecraft:wither_rose]
# Update check configuration: only reads the public Modrinth version list, uploads no data
update:
  # Whether to enable update checks
  enabled: true
  # Whether to tell regular players about a new version when they join
  notifyOnJoin: false
  # Only notify operators about a new version
  notifyOperatorsOnly: true
  # Whether pre-release versions also count as updates
  includePrerelease: false
# Skin configuration: skins shown on player heads, cached on the local disk
skin:
  # Whether to enable skins (when off, every head uses the default skin)
  enabled: true
  # Whether to look up offline players by name on Mojang (needs network access)
  lookupOfflinePlayers: true
  # Seconds to keep a cached skin; 0 keeps it until the cache file is deleted
  cacheSeconds: 86400
```

### Custom Home Icons

In the `/homes` GUI:

- Left-click a home to teleport
- Click the bottom compass, then left-click a Home to set the default without teleporting or changing its name/icon colors. Click the compass again to cancel. Middle-click remains available when the client supports it; use the compass in vanilla survival.
- Right-click a home to review its name and coordinates, then left-click Confirm to delete. Cancel or close to keep it.
- `Shift + Left-click` a home to open the vanilla item icon picker
- `Shift + Right-click` a home to quickly restore the default bed icon

After setting a default home, run `/home` without a name to teleport there. The
default selection does not change the name color or icon. The existing
`/defaulthome <name>` command remains available.

The picker displays 45 vanilla items per page and provides previous, next, back,
and reset controls. Only items in the `minecraft` namespace are listed; items
from other mods are excluded. Only the item registry ID is stored. Icon data is
stored in SQLite, and existing homes keep the default bed icon.

### Custom Warp Icons and Operator Permissions

All players can open `/warps` and left-click a warp to teleport. The following actions require administrator permissions:

- Right-click a warp to delete it
- `Shift + Left-click` a warp to open the vanilla item icon picker
- `Shift + Right-click` a warp to quickly restore the default Eye of Ender icon

`/setwarp`, `/delwarp`, `/renamewarp`, `/tpastorage`, `/tpareload`, and
`/tpaupdate` (also requires `update.enabled: true`) require operator permissions.
`/tpals` displays these administrative commands only to operators; the command tree
and its completions are filtered by player permissions and config switches too, so
players only see the commands they can use and operators see every enabled command.

### Server console

The dedicated server console counts as an operator. In the console:

- `/help` lists every enabled Teleport Player Assist command, including the ones that
  need a player in game.
- `/tpals` prints the complete command list, tagging entries that cannot be used from
  the console with "(players only)".
- `/tpaupdate` runs an update check and writes the full result card (versions, loader
  and both links) to the server log. `/tpareload` and `/tpastorage json-to-sqlite`
  also work there.
- Running a command that needs a player (for example `/home`, `/tpa`, `/warp` or
  `/setwarp`) replies "This command cannot be used from the console; only a player
  can run it in game." instead of failing with a raw error. Player visibility in game
  is unchanged.

`/tpareload` rereads `config.yml` and `storage.db`, synchronizes the bundled
English and Chinese language files, and clears the language cache. Pending
delayed teleports and TPA requests are cancelled so callbacks created with old
settings cannot run afterward. Current `/back` death locations are preserved.

## SQLite Storage and Legacy Data Import

Players, homes and warps are stored in SQLite. Older databases migrate automatically on first startup without a command. A storage.db.pre-v2-*.bak backup is created first, plus a storage.db.pre-v3-*.bak one when the schema moves to version 3; failure rolls back and preserves the old database.

If storage.db does not exist, an existing storage.json is imported automatically and retained. Existing SQLite takes precedence; the explicit import command replaces its data. To downgrade, stop the server and restore the pre-migration backup; older mods cannot read the new schema.


The runtime database is located at `config/tpa/storage.db`.

To explicitly replace an existing database with legacy JSON data, place
`storage.json` in `config/tpa/` and run this command as an operator.
Normal SQLite upgrades do not require this command:

```text
/tpastorage json-to-sqlite
```

A successful import automatically performs the same complete reload as
`/tpareload`, so imported data is loaded immediately without a restart. The source JSON file is
not deleted, and an existing `storage.db` is retained as a timestamped backup.
Data is first written to a temporary database and read back for verification;
the live database is updated transactionally only after verification succeeds. Archive or
remove the JSON after checking the import. The command refuses to run when the
JSON file is missing or empty.

## Language Files

Language files are located in `config/tpa/lang/`. The bundled `zh_cn.json` and
`en_us.json` files are synchronized on every startup:

- Missing keys are added using the bundled default translations
- Keys removed from the bundled files are also removed from external files
- Existing values are preserved, so customized translations are not overwritten
- A custom language selected in the configuration is synchronized too once `config/tpa/lang/<language>.json` exists (missing keys fall back to the bundled defaults); it is never created for you, so a typo in the configuration is not hidden
- Invalid built-in language files are backed up as `.bak` before being rebuilt

This makes new translation keys available automatically after a mod update.
You can also create another language file and select it in the configuration.

<br>

## Data Storage

- Config file: `config/tpa/config.yml`
- Language files: `config/tpa/lang/`
- SQLite player data: `config/tpa/storage.db`
- Legacy JSON import source (optional): `config/tpa/storage.json`

<br>

## Building

Use the repository's standard Gradle Wrapper; no separate Gradle installation is required. Without `-Pmc` the build targets Minecraft 26.3:

```bat
:: Windows
.\gradlew.bat clean build
```

```sh
# Linux / macOS
./gradlew clean build
```

To build every loader artifact for a given version:

```sh
./gradlew buildAll -Pmc=<version>
```

Available versions are `1.20.1`, `1.21`, `1.21.1`, `1.21.11`, `26.1`, `26.1.1`, `26.1.2`, `26.2`, `26.3`, `26.4` and `26.4.1`.

Artifacts: Fabric and Quilt land in `platform-fabric/build/libs` and `platform-quilt/build/libs`, Forge in `platform-forge/build/libs`, NeoForge in `platform-neoforge/build/libs`; the `dist/` directory at the repository root collects every version per loader.

Gradle runs on JDK 25; the compile target comes from `java_version` in `versions/mc-<version>/gradle.properties`: Java 17 for 1.20.1, Java 21 for 1.21, 1.21.1 and 1.21.11, and Java 25 for 26.x.

If you encounter any issues, please submit an [Issue](https://github.com/Tinmoli/TeleportPlayerAssist/issues)

<br>

## Credits and origin

- This project is a derivative of [Teleport Commands](https://github.com/MrSn0wy/TeleportCommands), originally created by [Mr. Snowy (MrSn0wy)](https://github.com/MrSn0wy), and is maintained and extended by Tinmoli.
- [Dalict](https://github.com/Dalict) — Contributions and support
