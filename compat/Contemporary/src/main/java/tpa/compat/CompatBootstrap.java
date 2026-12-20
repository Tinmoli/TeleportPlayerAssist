package tpa.compat;

import tpa.compatcontemporary.GenerationChunkAccess;
import tpa.compatcontemporary.GenerationArguments;
import tpa.compatcontemporary.GenerationBiomes;
import tpa.compatcontemporary.GenerationChat;
import tpa.compatcontemporary.GenerationCommandDispatch;
import tpa.compatcontemporary.GenerationCommandNodes;
import tpa.compatcontemporary.GenerationIds;
import tpa.compatcontemporary.GenerationProfiles;
import tpa.compatcontemporary.GenerationSounds;
import tpa.compatcontemporary.GenerationTeleports;
import tpa.compatcontemporary.GenerationWorld;
import tpa.compatcontemporary.OwnerPermissions;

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