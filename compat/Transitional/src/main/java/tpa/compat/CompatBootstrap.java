package tpa.compat;

import tpa.compattransitional.GenerationChunkAccess;
import tpa.compattransitional.GenerationArguments;
import tpa.compattransitional.GenerationBiomes;
import tpa.compattransitional.GenerationChat;
import tpa.compattransitional.GenerationCommandDispatch;
import tpa.compattransitional.GenerationCommandNodes;
import tpa.compattransitional.GenerationIds;
import tpa.compattransitional.GenerationProfiles;
import tpa.compattransitional.GenerationSounds;
import tpa.compattransitional.GenerationTeleports;
import tpa.compattransitional.GenerationWorld;
import tpa.compattransitional.OwnerPermissions;

/**
 * Installs the compat implementations for the Minecraft generation this module targets.
 *
 * <p>Every compat module exposes this exact class name, so platform and business code never
 * names a generation. Exactly one compat module is on the classpath per build.
 */
public final class CompatBootstrap {

    private CompatBootstrap() {}

    public static void install() {
        Permissions.setImpl(new OwnerPermissions());
        ChunkAccess.setImpl(new GenerationChunkAccess());
        Ids.setImpl(new GenerationIds());
        World.setImpl(new GenerationWorld());
        Biomes.setImpl(new GenerationBiomes());
        Chat.setImpl(new GenerationChat());
        Teleports.setImpl(new GenerationTeleports());
        Profiles.setImpl(new GenerationProfiles());
        Sounds.setImpl(new GenerationSounds());
        CommandDispatch.setImpl(new GenerationCommandDispatch());
        Arguments.setImpl(new GenerationArguments());
        CommandNodes.setImpl(new GenerationCommandNodes());
    }
}