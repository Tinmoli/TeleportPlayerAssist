package tpa.rtp;

import tpa.compat.World;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import tpa.compat.Biomes;
import tpa.compat.Ids;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Main-thread only. No live world objects escape into the snapshot. */
final class RtpTerrainAnalyzer {
    /** Registry lookups are frozen after server start, so one id table is enough. */
    private static volatile Map<Block, String> blockIds;

    /** Parsed rule sets, keyed by the raw rule lists so a config reload gets a fresh entry. */
    private static final Map<String, ParsedRules> RULE_CACHE = new HashMap<>();

    private record ParsedRules(
            Set<String> floorIds,
            List<TagKey<Block>> floorTags,
            Set<String> biomeIds,
            List<TagKey<net.minecraft.world.level.biome.Biome>> biomeTags) {}

    static RtpTerrainProfile capture(
            ServerLevel world,
            int x,
            int z,
            boolean interior,
            List<String> floors,
            List<String> biomes) {
        if (world.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) return null;
        int minY = World.minY(world), maxY = World.maxY(world);
        byte[] cells = new byte[maxY - minY + 1];
        boolean[] bannedBiomes = new boolean[cells.length];
        ParsedRules rules = rulesFor(floors, biomes);
        Set<String> floorIds = rules.floorIds();
        List<TagKey<Block>> floorTags = rules.floorTags();
        Set<String> biomeIds = rules.biomeIds();
        List<TagKey<net.minecraft.world.level.biome.Biome>> biomeTags = rules.biomeTags();
        for (int y = minY; y <= maxY; y++) {
            BlockPos position = new BlockPos(x, y, z);
            BlockState state = world.getBlockState(position);
            String blockId = blockId(state.getBlock());
            boolean blockedFloor =
                    blockId.equals("minecraft:bedrock") || floorIds.contains(blockId);
            if (!blockedFloor) {
                for (TagKey<Block> tag : floorTags) {
                    if (state.is(tag)) {
                        blockedFloor = true;
                        break;
                    }
                }
            }
            byte flags;
            if (!state.getFluidState().isEmpty()) flags = RtpTerrainProfile.LIQUID;
            else if (state.is(BlockTags.LEAVES)) flags = RtpTerrainProfile.LEAVES;
            else if (blockedFloor) flags = RtpTerrainProfile.BAD;
            // Anything a player standing there could share the cell with counts as passable.
            // Asking the block itself (air or replaceable, like grass, ferns and snow layers)
            // keeps this correct on every generation, where the plant ids differ.
            else if ((state.isAir() || state.canBeReplaced())
                    && state.getCollisionShape(world, position).isEmpty())
                flags = RtpTerrainProfile.PASSABLE;
            else if (state.isFaceSturdy(world, position, Direction.UP)
                    && state.getCollisionShape(world, position).max(Direction.Axis.Y) == 1.0)
                flags = RtpTerrainProfile.FLOOR;
            else flags = RtpTerrainProfile.BAD;
            cells[y - minY] = flags;
            if (y > minY
                    && cells[y - minY - 1] == RtpTerrainProfile.FLOOR
                    && flags == RtpTerrainProfile.PASSABLE) {
                var biome = world.getBiome(position);
                boolean banned =
                        biome.unwrapKey()
                                .map(key -> biomeIds.contains(Ids.keyId(key)))
                                .orElse(false);
                if (!banned) {
                    for (TagKey<net.minecraft.world.level.biome.Biome> tag : biomeTags) {
                        if (biome.is(tag)) {
                            banned = true;
                            break;
                        }
                    }
                }
                bannedBiomes[y - minY] = banned;
            }
        }
        int highestFloor = maxY - 2;
        if (interior)
            highestFloor = Math.min(highestFloor, minY + world.dimensionType().logicalHeight() - 3);
        return new RtpTerrainProfile(minY, cells, bannedBiomes, interior, highestFloor);
    }

    /**
     * Cheap surface estimate for one column, computed from the noise router alone.
     *
     * <p>The generator height lookup answers from the world-generation heightmap, so no
     * chunk is created and nothing is scheduled. Only the top solid block is considered, which is
     * why a result at or below sea level is enough to reject the candidate: anything that low is
     * ocean, a river bed or a deep ravine floor, and the strict column analysis would reject it
     * anyway.
     *
     * @return the estimated surface height, or {@link Integer#MIN_VALUE} when it cannot be sampled
     */
    static int estimatedSurfaceY(ServerLevel world, int x, int z) {
        try {
            return world.getChunkSource()
                    .getGenerator()
                    .getFirstFreeHeight(
                            x,
                            z,
                            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                            world,
                            world.getChunkSource().randomState());
        } catch (RuntimeException exception) {
            return Integer.MIN_VALUE;
        }
    }

    /** Sea level of the generator, used as the floor of the height prefilter. */
    static int seaLevel(ServerLevel world) {
        return world.getChunkSource().getGenerator().getSeaLevel();
    }

    /**
     * Answers whether the biome at one position is blacklisted, without loading its chunk.
     *
     * <p>The compat biome probe samples the noise router directly, so this costs
     * no chunk generation and no main-thread stall. It only exists on the server level; the
     * {@code LevelReader} variant would ask for a chunk and can therefore never be used here.
     * A generator that cannot sample a position (a custom one, typically) is treated as allowed so
     * a prefilter can never veto a candidate the search could otherwise have used.
     */
    static boolean bannedBiomeAt(
            ServerLevel world, int x, int y, int z, List<String> biomes) {
        ParsedRules rules = rulesFor(List.of(), biomes);
        Set<String> biomeIds = rules.biomeIds();
        List<TagKey<net.minecraft.world.level.biome.Biome>> biomeTags = rules.biomeTags();
        if (biomeIds.isEmpty() && biomeTags.isEmpty()) return false;
        try {
            Holder<net.minecraft.world.level.biome.Biome> biome =
                    Biomes.uncachedBiome(
                            world,
                            QuartPos.fromBlock(x),
                            QuartPos.fromBlock(y),
                            QuartPos.fromBlock(z));
            if (biome.unwrapKey().map(key -> biomeIds.contains(Ids.keyId(key))).orElse(false))
                return true;
            for (TagKey<net.minecraft.world.level.biome.Biome> tag : biomeTags) {
                if (biome.is(tag)) return true;
            }
        } catch (RuntimeException exception) {
            return false;
        }
        return false;
    }

    /** Cached parse of the configured blacklists; reloading config yields new list instances. */
    private static ParsedRules rulesFor(List<String> floors, List<String> biomes) {
        String key = String.join("\u0001", floors) + "\u0002" + String.join("\u0001", biomes);
        ParsedRules cached = RULE_CACHE.get(key);
        if (cached != null) return cached;
        ParsedRules parsed = parse(floors, biomes);
        if (RULE_CACHE.size() > 64) RULE_CACHE.clear();
        RULE_CACHE.put(key, parsed);
        return parsed;
    }

    private static ParsedRules parse(List<String> floors, List<String> biomes) {
        Set<String> floorIds = new HashSet<>();
        List<TagKey<Block>> floorTags = new ArrayList<>();
        for (String rule : floors) {
            if (rule.startsWith("#")) {
                TagKey<Block> tag = Ids.blockTag(rule.substring(1));
                if (tag != null) floorTags.add(tag);
            } else {
                floorIds.add(normalize(rule));
            }
        }
        Set<String> biomeIds = new HashSet<>();
        List<TagKey<net.minecraft.world.level.biome.Biome>> biomeTags = new ArrayList<>();
        for (String rule : biomes) {
            if (rule.startsWith("#")) {
                TagKey<net.minecraft.world.level.biome.Biome> tag = Ids.biomeTag(rule.substring(1));
                if (tag != null) biomeTags.add(tag);
            } else {
                biomeIds.add(normalize(rule));
            }
        }
        return new ParsedRules(floorIds, List.copyOf(floorTags), biomeIds, List.copyOf(biomeTags));
    }

    private static String blockId(Block block) {
        Map<Block, String> ids = blockIds;
        if (ids == null) {
            ids = buildBlockIds();
            blockIds = ids;
        }
        String cached = ids.get(block);
        if (cached != null) return cached;
                // A modded block registered after the table was built falls back to the registry.
        return Ids.blockId(block);
    }

    private static Map<Block, String> buildBlockIds() {
        Map<Block, String> ids = new IdentityHashMap<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            String id = Ids.blockId(block);
            if (!id.isEmpty()) ids.put(block, id);
        }
        return ids;
    }

    private static String normalize(String rule) {
        return rule.contains(":") ? rule : "minecraft:" + rule;
    }
}
