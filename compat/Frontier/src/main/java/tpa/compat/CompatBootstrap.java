package tpa.compat;

import tpa.compatfrontier.GenerationChunkAccess;
import tpa.compatfrontier.GenerationArguments;
import tpa.compatfrontier.GenerationBiomes;
import tpa.compatfrontier.GenerationChat;
import tpa.compatfrontier.GenerationCommandDispatch;
import tpa.compatfrontier.GenerationCommandNodes;
import tpa.compatfrontier.GenerationIds;
import tpa.compatfrontier.GenerationProfiles;
import tpa.compatfrontier.GenerationSounds;
import tpa.compatfrontier.GenerationTeleports;
import tpa.compatfrontier.GenerationWorld;
import tpa.compatfrontier.OwnerPermissions;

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