# Changelog

All notable changes to this project will be documented in this file.

---

## [Unreleased]

---

## [1.0.9] - 2026-12-10

### Added

- **Minecraft 26.4 on Fabric, Quilt and Forge.** Forge uses 67.0.8; NeoForge is not included yet because it only has pre-release builds.
- **Minecraft 26.4.1 on Fabric, Quilt and Forge.** Reuses the Frontier compat generation; Forge uses 68.0.1; NeoForge is not included yet because it only has pre-release builds.

### Fixed

- **Command visibility and completions follow settings and permissions.** Players only see and complete commands they can use; operators see every enabled command; commands disabled in the config are hidden.
- **26.x operator permission is OP level 2 again.** `COMMANDS_GAMEMASTER` (level 2) replaces the level-4 check, restoring administrator commands for OP level 2.
- **Update check results are clearer; manual checks are unlimited.** `/tpaupdate` has no cooldown and shows a colored multi-line card with remote/local version, game version, loader and clickable Modrinth/GitHub links. No matching published version is reported clearly instead of as `unknown`.
- **Server console support and complete help.** In the console, `/help` lists every enabled command, `/tpals` marks player-only entries, `/tpaupdate` writes the full result card to the log, and player-only commands reply with a clear message.
- **Passive update checks run once at server startup.** One automatic check when `update.enabled` is true; `/tpareload` does not re-trigger it. `update.checkIntervalMinutes` is removed and cleaned from old configs.

---

## [1.0.8] - 2026-12-04

### Added

- **Quilt, NeoForge and Forge support.** The same feature set now runs on Fabric, Quilt, NeoForge and Forge.
- **Nine game versions.** 1.20.1, 1.21, 1.21.1, 1.21.11, 26.1, 26.1.1, 26.1.2, 26.2 and 26.3 are supported; Forge covers all nine while NeoForge covers eight, because NeoForge has no release before 1.20.2.
- **Death points survive restarts.** The death location is stored in the world database, so `/back` still returns to where the player died after a server restart or a re-login; a new `back.deathExpireSeconds` setting controls how long it is kept, with `0` meaning forever.
- **Manual update check.** A new `/tpaupdate` command and `update` config section control the check interval, whether pre-releases are included and who is notified.
- **Real skins in the chest menus.** Player heads prefer the skin of an online player, prefer SkinsRestorer when it is installed, can look a player up by name on offline servers, and fall back to the default head only when everything fails; a new `skin` config section can disable lookups or change the cache lifetime.

### Changed

- **Random teleport (`/rtp`)** A search always resolves within `rtp.searchDeadlineSeconds` instead of hanging; a new `rtp.worlds` whitelist defaults to the overworld alone and can be edited; the section dropped the failure cooldown, attempt cap, overall timeout, chunk-load timeout and damage protection, and gained seven keys for search timing, pipeline depth, one chunk-load timeout, attempts per tick, border margin and the two prefilters. A tree canopy no longer rejects a column — the search walks through the leaves and lands on the ground below — and two prefilters drop blacklisted biomes and columns at or below sea level before any chunk is generated, so a search succeeds in a world that was never pre-generated.
- **The config file maintains itself.** On startup and on `/tpareload` the mod fills in missing keys, removes obsolete ones together with their comment lines and refreshes outdated comment text, while user values and user-written comments are left untouched and all changes are written in a single pass.
- **Language files stay in sync.** Startup and `/tpareload` add new bundled keys and drop keys removed from the bundle, keep player translations and player-added keys, include custom language files in the sync, and log a single summary line per sync.
- **Update notifications go to operators by default.** Regular players no longer get a new-version notice when they join (off by default), while operators still do.

### Fixed

- A queued delayed teleport no longer fires after it was replaced or cancelled.
- Teleport particles and countdowns no longer touch player and world state from an async thread, and no longer keep the server process alive.
- TPA request reminders are no longer shown as expired by mistake, requests are removed exactly at 120 seconds, and no expiry reminder is sent after a request was accepted or denied.
- The accept and deny buttons in TPA chat messages now run on the first click without a second confirmation.
- Running player-only commands from the console no longer fails with a context error.
- The `back`, `home`, `tpa`, `warp`, `spawn` and `rtp` toggles now really take effect, and released builds no longer ignore the Warp toggle.
- `home.playerMaximum` is enforced: extra homes cannot be created past the limit, a duplicate name is no longer reported as over the limit, and negative values are corrected to `0`.
- An older or partly damaged save file with empty fields no longer breaks startup.
- `/rtp` no longer fails to find a safe spot when the target chunk is not loaded yet, checks headroom at the landing spot and limits the search height in the Nether.
- `/rtp` no longer refuses every forest, taiga and jungle column because of the canopy above the ground, and a successful landing now clears the fall distance so the teleport itself cannot turn into fall damage.
- `/tpals` now shows the storage import command to operators and no longer adds a redundant operator suffix to operator commands.
- On Fabric, clicking a button in the icon menus now responds, where clicks previously did nothing.

---

## [1.0.7] - 2026-09-27

- Reorganize Java packages and file names, separate configuration/storage models and split language, messaging and teleport helpers into focused classes. Normalize naming, imports and formatting without changing gameplay or storage schemas.
- Preserve legacy JSON field names explicitly after renaming Java fields. Move bundled resources under `assets/tpa/`, use the literal mod ID in Fabric metadata and relative README logo paths.

- Keep configuration comments focused on purpose, units and allowed values; refresh known generated RTP comments without changing values or other custom notes.
- Place RTP usage and the complete configuration example in the README configuration section; keep change and migration history in the changelog.

- Remove RTP destination caching and fixed search intervals; sample a uniform annulus around the target dimension spawn and teleport as soon as safe.


- Replace synchronous RTP chunk generation with nonblocking requests polled on server ticks.
- Two workers process coordinates and immutable safety snapshots; chunk operations, reads, final checks and teleports stay on the main thread. Default request concurrency is ten; excess requests are rejected.
- Default to a 15-second request timeout, five-second chunk timeout and ten attempts; unresolved timed-out loads keep their slots until drained.
- Refresh search feedback every second and replace it on completion; fix missing cooldown seconds caused by an incorrect placeholder index.
- Apply configurable success/failure cooldowns after outcomes (defaults 30/30 seconds). Preserve existing cooldown and concurrency values and add missing settings with comments.
- Support all dimensions, automatic surface/interior search modes and per-dimension center, range, mode and blacklist overrides.
- Reject fluids, waterlogged blocks, leaves and bedrock floors, exclude ocean/river biomes and provide 60 ticks of ordinary damage protection after success.
- Clear state on reload/shutdown and cancel requests on disconnect, death or dimension change; drain old generation before starting another.
- Verify nonblocking chunk entry points and lifecycle mixin targets across six game versions.


- Load RTP target chunks before reading terrain height; check head fluids and keep Nether searches below the roof.
- Add a compass selection mode for default Homes in vanilla survival, retaining supported middle-click behavior and existing name/icon colors.
- Require confirmation before deleting a Home, with name and coordinate preview and a cancel button.
- Add regression coverage for terrain searches, default Home persistence, player UUID isolation and menu item registration across six supported versions.

---

## [1.0.6] - 2026-09-26

- Store players, homes and warps in relational SQLite tables; normal edits write only affected records.
- Automatically back up, migrate and verify legacy SQLite in a transaction; automatically import legacy JSON on first startup when no database exists.
- Update default homes atomically during rename/deletion; failed writes preserve memory and stale menus cannot edit reloaded objects.
- Share implementation and regression tests across six versions, including the Warp enabled check previously missing from release sources.
- Check headroom for safe destinations; use terrain height, world borders and ceiling limits for RTP, with annular sampling.
- Setting the default home preserves its name and icon colors. Teleport particle effects are retained.
- Add Minecraft 26.3 with SGUI 2.2.0+26.3; upgrade Gradle to 9.6.0 and Loom to 1.17.3.
- Add migration regression tests and a six-version CI build matrix.

---

## [1.0.5] - 2026-07-26

### Fixed
- Fixed a regression that made chat TPA accept/deny buttons require an additional command execution confirmation

### Improved
- `/tpaaccept` and `/tpadeny` now keep unconditional command nodes and check `tpa.enabled` during execution, preserving direct button execution and the configuration switch

---

## [1.0.4] - 2026-07-24

### Added
- Added a paginated icon picker for freely choosing Home or Warp icons from all vanilla items
- The Homes GUI supports middle-clicking a home to make it the default for `/home`
- Home and Warp GUI action hints are split across two lore lines to avoid overly long text
- The Homes GUI opens the picker with `Shift + Left-click` and quickly resets the icon with `Shift + Right-click`
- Home icon data is stored in SQLite and remains compatible with existing homes without an icon field
- Added custom icons to the Warps GUI; only players with administrator permissions can open the icon picker or reset warp icons
- Made SQLite the only runtime storage, always using `config/tpa/storage.db`
- Added the `/tpastorage json-to-sqlite` command requiring administrator permissions for importing legacy `storage.json` into `storage.db`
- Added the `/tpareload` command requiring administrator permissions for reloading configuration, SQLite data, and language files without restarting
- Added the SQLite JDBC dependency and bundled the driver into the mod JAR
- Added five fully independent projects for Minecraft 1.21.11, 26.1, 26.1.1, 26.1.2, and 26.2

### Fixed
- Fixed `back/home/tpa/warp/spawn/rtp.enabled` configuration switches having no effect
- Fixed queued stale teleport tasks potentially running after a delayed teleport was replaced or cancelled
- Fixed teleport particle/countdown timers accessing player and world state off-thread or keeping the JVM alive
- Fixed TPA reminders incorrectly saying a request had already expired and requests not being removed exactly at 120 seconds
- Fixed player-only `/tpaaccept` and `/tpadeny` potentially failing when invoked from the console
- Fixed null fields in legacy or partially damaged storage potentially preventing startup
- Fixed external language files missing new translation keys after a mod update, which caused raw keys to appear in chat and GUIs
- Unified administrator command visibility so regular players no longer see warp management or storage conversion commands in `/tpals`
- Fixed `/tpals` not showing the JSON-to-SQLite import command to operators
- Fixed a race that could send an expiration reminder after a TPA request was accepted or denied
- Fixed the `home.playerMaximum` configuration not being enforced
- Fixed players being able to create additional homes after reaching the configured limit
- Fixed duplicate home names being incorrectly reported as a limit error when the player was at the limit

### Improved
- Bundled English and Chinese language files are now synchronized on startup: new keys are added, obsolete keys are removed, and existing custom values are preserved
- Invalid built-in language files are backed up and restored from bundled content
- Configuration files are now explicitly written using UTF-8
- Removed `storage.backend`, the JSON runtime backend, and the SQLite-to-JSON command
- JSON imports are written to a temporary database, read back for verification, existing databases are backed up before replacement, and a full reload runs automatically after success
- JSON imports are loaded immediately and rejected when the source is missing or empty
- Negative delays, invalid RTP ranges, and reminder times outside the request lifetime are normalized safely
- Custom GUI icons now hide built-in attack damage, attack speed, and tool attribute lines
- Negative `home.playerMaximum` values are normalized to `0`
- Adapted to Minecraft 26.2 combining colored bed and stained glass pane constants into the `ColorCollection` API
- collecting all five JARs in `dist/`
- Updated the English and Chinese READMEs with fixed SQLite storage and legacy JSON import instructions

---

## [1.0.3] - 2026-03-31

### Major Changes
- **Upgraded to Minecraft 26.1** - Full support for Fabric 26.1 (Java 25)
- **Removed Multi-Platform Support** - Removed NeoForge and Quilt loader support, transitioned to Fabric-only project

> **Note**: Starting from v1.0.3, this project is now a Fabric-only mod. NeoForge and Quilt are no longer supported.

### Technical Updates
- **Build Chain Upgrade**:
  - Fabric Loom upgraded to 1.15-SNAPSHOT
  - Java version upgraded to 25
  - Removed Mappings dependency (using Mojang official mappings)

- **API Adaptations**:
  - Fixed compilation errors caused by removal of `ServerPlayer.displayClientMessage()`
  - Added `tools.sendPlayerMessage()` unified message sending method (Action Bar uses `ClientboundSetActionBarTextPacket`, chat uses `sendSystemMessage`)
  - Adapted to sgui 2.0+ new API (`setCallback` signature changes)
  - Removed `GuiElementBuilder.setSkullOwner()` calls (API removed)

### Bug Fixes
- Fixed GUI callback method ambiguity errors
- Fixed deprecated message sending API calls in all command classes

---

## [1.0.2] - 2026-03-23

### Added
- Config option `tpa.requestExpireReminder`: Reminder time before TPA request expires (seconds). Set to `0` to disable (previously fixed at 30 seconds)
- `/spawn` command now reads `spawn.world_id` from config, supporting custom spawn dimensions (previously hardcoded to Overworld)

### Fixed
- Fixed `ConcurrentModificationException` in `StorageManager.cleanup()` when removing elements during for-each loop
- Fixed resource leaks in `StorageLoader` and `StorageMigrator` where `FileReader` was not closed
- Fixed `StorageLoader` not returning early after initialization when storage file doesn't exist, causing continued migration logic
- Fixed race condition in `tpa.java` `exportBuiltinLangFiles()` due to repeated `listFiles()` calls
- Fixed TPA expiration reminder Timer still triggering and sending invalid messages after request accept/deny
- Fixed TPA accept/deny button click commands not quoting player names, causing parsing failures for names with spaces
- Fixed `DeathLocationStorage` using non-thread-safe `HashMap`, changed to `ConcurrentHashMap`
- Fixed `/rtp` command only attempting one random location, which almost always failed in ocean/void worlds. Now retries up to 10 times
- Removed leftover debug `System.out.println` in `warp.java`

### Improved
- Added in-memory cache for `tools.getTranslatedText()`, avoiding disk reads on every message, improving performance
- Changed `Random` to `ThreadLocalRandom` in `TeleportDelayManager` and `tools` to eliminate multi-threading contention
- Removed unused `ModCommand` enum
- Removed dead code methods `PrintHomes()` and `PrintWarps()` that were replaced by GUI

---

## [1.0.1] - 2026-03-21

### Added
- `/rtp` command: Random teleportation to random locations in the world, supports dimension specification
- Config option `rtp.enabled`: Enable/disable random teleport feature
- Config options `rtp.minRange` and `rtp.maxRange`: Set random teleport range (blocks)
- Configuration auto-upgrade: Automatically detects and fills missing config options on new version startup
- Chinese comments automatically added to each config item for easy reading and editing
- Added Quilt support (built on Fabric compatibility layer)
- Created NeoForge subproject

### Fixed
- Fixed `/tpaaccept` and `/tpadeny` command permission checks requiring confirmation execution
- Fixed `/back` and `/spawn` command force teleport button permission check issues
- Fixed snakeyaml dependency loss after server restart (properly bundled using Gradle `include`)
- Fixed TPA teleport countdown movement detection not working (changed to main thread player position reading)

### Improved
- Config system supports incremental updates, new config items won't overwrite user-modified content
- All chat box buttons unified to use chained syntax
- `settings.gradle` added NeoForge / Quilt Maven repositories, with `exclusiveContent` for precise dependency filtering

---

## [1.0.0] - 2026-03-16

### Added
- `/tpals` command: Display all available commands and their descriptions
- `/tpa` delayed teleport system: Countdown after accepting request (default 3 seconds), with actionbar countdown and enchanting table particle effects
- Config option `tpa.delay`: Set teleport wait time in seconds, 0 for instant teleport
- Config option `tpa.cancelOnMove`: Cancel pending teleport when player moves
- Language support: `zh_cn` (Simplified Chinese), `en_us` (English)

### Fixed
- None
