package tpa.config;

import java.util.ArrayList;
import java.util.List;

public class ModConfig {
    public String language = "zh_cn";
    /**
     * Global teleport timing. Every teleport source (home, warp, spawn, back, tpa, rtp) reads this
     * first; a section can still override the wait with its own non-negative {@code delay}.
     */
    public Teleport teleport = new Teleport();

    public Back back = new Back();
    public Home home = new Home();
    public Tpa tpa = new Tpa();
    public Warp warp = new Warp();
    public Spawn spawn = new Spawn();
    public Rtp rtp = new Rtp();
    public Update update = new Update();
    public Skin skin = new Skin();

    /** Global teleport wait and move-cancellation, shared by every teleport source. */
    public static class Teleport {
        /** Seconds to wait before teleporting; 0 teleports instantly. */
        public int delay = 3;

        /** Cancel a pending teleport as soon as the traveller leaves the starting block. */
        public boolean cancelOnMove = true;

        /** Play a sound hint to the player who receives a teleport request. */
        public boolean requestSound = true;

        public int getDelay() {
            return delay;
        }

        public boolean isCancelOnMove() {
            return cancelOnMove;
        }

        public boolean isRequestSound() {
            return requestSound;
        }
    }

    /**
     * Resolves the effective wait for one teleport source: a non-negative per-section value wins,
     * otherwise the global {@link Teleport#delay} applies.
     */
    public int resolveDelay(int sectionDelay) {
        return sectionDelay >= 0 ? sectionDelay : teleport.delay;
    }

    public static class Back {
        public boolean enabled = true;
        public boolean deleteAfterTeleport = false;
        public int deathExpireSeconds = 0;
        /** Seconds to wait; -1 follows {@link Teleport#delay}. */
        public int delay = -1;

        public int getDelay() {
            return delay;
        }

        public boolean isEnabled() {
            return enabled;
        }

        public boolean isDeleteAfterTeleport() {
            return deleteAfterTeleport;
        }

        public int getDeathExpireSeconds() {
            return deathExpireSeconds;
        }
    }

    public static class Home {
        public boolean enabled = true;
        public int playerMaximum = 20;
        public boolean deleteInvalid = false;
        /** Seconds to wait; -1 follows {@link Teleport#delay}. */
        public int delay = -1;

        public boolean isEnabled() {
            return enabled;
        }

        public int getPlayerMaximum() {
            return playerMaximum;
        }

        public boolean isDeleteInvalid() {
            return deleteInvalid;
        }

        public int getDelay() {
            return delay;
        }
    }

    public static class Tpa {
        public boolean enabled = true;
        /** Seconds to wait; -1 follows {@link Teleport#delay}. */
        public int delay = -1;
        public int requestExpireReminder = 30;

        public boolean isEnabled() {
            return enabled;
        }

        public int getDelay() {
            return delay;
        }

        public int getRequestExpireReminder() {
            return requestExpireReminder;
        }
    }

    public static class Warp {
        public boolean enabled = true;
        public boolean deleteInvalid = false;
        /** Seconds to wait; -1 follows {@link Teleport#delay}. */
        public int delay = -1;

        public int getDelay() {
            return delay;
        }

        public boolean isEnabled() {
            return enabled;
        }

        public boolean isDeleteInvalid() {
            return deleteInvalid;
        }
    }

    public static class Spawn {
        public boolean enabled = true;
        public String world_id = "minecraft:overworld";
        /** Seconds to wait; -1 follows {@link Teleport#delay}. */
        public int delay = -1;

        public int getDelay() {
            return delay;
        }

        public boolean isEnabled() {
            return enabled;
        }

        public String getWorldId() {
            return world_id;
        }
    }

    public static class Rtp {
        public boolean enabled = true;
        public int minRange = 1000;
        public int maxRange = 2000;
        public boolean cooldownEnabled = true;
        public int cooldownSeconds = 30;
        public int maxConcurrentLoads = 10;
        /** How long one search may keep trying before it reports failure, in seconds. */
        public int searchDeadlineSeconds = 15;
        /** Candidates kept in flight at once, so chunk generation overlaps. */
        public int pipelineDepth = 6;
        /** How long one candidate may take to load before it is dropped, in seconds. */
        public int chunkLoadTimeoutSeconds = 5;
        /** How many candidates may be queued in a single server tick. */
        public int attemptsPerTick = 8;
        /** Candidates closer than this to the world border are dropped, in blocks. */
        public int borderMargin = 16;
        /** Reject a blacklisted biome before its chunk is requested. */
        public boolean biomePrefilter = true;
        /** Reject a column that sits at or below sea level before its chunk is requested. */
        public boolean heightPrefilter = true;
        /** Worlds that allow random teleport; an empty list leaves every world enabled. */
        public List<String> worlds = new ArrayList<>(List.of("minecraft:overworld"));
        public List<String> biomeBlacklist =
                new ArrayList<>(List.of("#minecraft:is_ocean", "#minecraft:is_river"));
        public List<String> floorBlacklist =
                new ArrayList<>(
                        List.of(
                                "minecraft:lava",
                                "minecraft:water",
                                "minecraft:magma_block",
                                "minecraft:powder_snow",
                                "#minecraft:leaves",
                                "minecraft:cactus",
                                "minecraft:fire",
                                "minecraft:soul_fire",
                                "minecraft:sweet_berry_bush",
                                "minecraft:cobweb",
                                "minecraft:campfire",
                                "minecraft:soul_campfire",
                                // Standing on either of these hurts or traps the player without
                                // looking dangerous, which is worse than an obvious lava pool.
                                "minecraft:pointed_dripstone",
                                "minecraft:wither_rose"));
        public boolean isEnabled() {
            return enabled;
        }

        public int getMinRange() {
            return minRange;
        }

        public int getMaxRange() {
            return maxRange;
        }

        public long getSearchDeadlineMillis() {
            return searchDeadlineSeconds * 1000L;
        }

        public int getPipelineDepth() {
            return pipelineDepth;
        }

        public long getChunkLoadTimeoutMillis() {
            return chunkLoadTimeoutSeconds * 1000L;
        }

        public int getAttemptsPerTick() {
            return attemptsPerTick;
        }

        public int getBorderMargin() {
            return borderMargin;
        }

        public boolean isBiomePrefilter() {
            return biomePrefilter;
        }

        public boolean isHeightPrefilter() {
            return heightPrefilter;
        }
    }

    /** Player-head skin resolution. */
    public static class Skin {
        /** Master switch; when off every head uses the default skin. */
        public boolean enabled = true;

        /** Look up offline players on Mojang by name so their real skin still shows. */
        public boolean lookupOfflinePlayers = true;

        /** Seconds a resolved skin stays cached on disk; 0 keeps it until the file is deleted. */
        public int cacheSeconds = 86400;

        public boolean isEnabled() {
            return enabled;
        }

        public boolean isLookupOfflinePlayers() {
            return lookupOfflinePlayers;
        }

        public int getCacheSeconds() {
            return cacheSeconds;
        }
    }

    /** Optional update notification. Every field here only affects messaging; no gameplay data. */
    public static class Update {
        public boolean enabled = true;
        /** Off by default: only operators hear about a newer build unless this is enabled. */
        public boolean notifyOnJoin = false;
        /** Only operators are told about a newer build; players never see the nag. */
        public boolean notifyOperatorsOnly = true;
        public int checkIntervalMinutes = 360;
        public boolean includePrerelease = false;

        public boolean isEnabled() {
            return enabled;
        }

        public boolean isNotifyOnJoin() {
            return notifyOnJoin;
        }

        public boolean isNotifyOperatorsOnly() {
            return notifyOperatorsOnly;
        }

        public int getCheckIntervalMinutes() {
            return checkIntervalMinutes;
        }

        public boolean isIncludePrerelease() {
            return includePrerelease;
        }
    }
}