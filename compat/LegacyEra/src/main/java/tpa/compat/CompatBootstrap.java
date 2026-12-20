package tpa.compat;

import tpa.compatlegacyera.GenerationArguments;
import tpa.compatlegacyera.GenerationBiomes;
import tpa.compatlegacyera.GenerationChat;
import tpa.compatlegacyera.GenerationCommandDispatch;
import tpa.compatlegacyera.GenerationCommandNodes;
import tpa.compatlegacyera.GenerationChunkAccess;
import tpa.compatlegacyera.GenerationIds;
import tpa.compatlegacyera.GenerationProfiles;
import tpa.compatlegacyera.GenerationSounds;
import tpa.compatlegacyera.GenerationTeleports;
import tpa.compatlegacyera.GenerationWorld;
import tpa.compatlegacyera.OwnerPermissions;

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