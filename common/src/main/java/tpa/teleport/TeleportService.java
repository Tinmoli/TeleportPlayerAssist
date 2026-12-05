package tpa.teleport;

import tpa.compat.Sounds;
import tpa.compat.Teleports;
import static net.minecraft.sounds.SoundEvents.ENDERMAN_TELEPORT;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import tpa.TpaMod;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

public final class TeleportService {

    // One daemon scheduler for every post-teleport step; per-teleport Timer instances used to
    // leak a thread each time.
    private static final ScheduledExecutorService SCHEDULER =
            Executors.newSingleThreadScheduledExecutor(
                    runnable -> {
                        Thread thread = new Thread(runnable, "tpa-post-teleport-particles");
                        thread.setDaemon(true);
                        return thread;
                    });

    private static final SoundEvent ENDERMAN_TELEPORT_EVENT =
            Sounds.variableRange(ENDERMAN_TELEPORT);

    public static void teleport(ServerPlayer player, ServerLevel world, Vec3 destination) {
        // 传送前粒子 + 末影人音效
        spawnEnchantBurst(world, player.getX(), player.getY() + 1.6, player.getZ(), 40);
        world.playSound(
                null,
                player.blockPosition(),
                ENDERMAN_TELEPORT_EVENT,
                SoundSource.PLAYERS,
                0.4f,
                1.0f);

        boolean flying = player.getAbilities().flying;
        Teleports.to(player, world, destination.x, destination.y, destination.z);
        if (flying) {
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
        }

        // 传送完成：末影人音效
        world.playSound(
                null,
                player.blockPosition(),
                ENDERMAN_TELEPORT_EVENT,
                SoundSource.PLAYERS,
                0.6f,
                1.0f);

        // Reuse the shared scheduler and hop back to the server thread before touching
        // player/world state.
        SCHEDULER.schedule(
                () ->
                        TpaMod.SERVER.execute(
                                () -> {
                                    if (player.isAlive() && !player.hasDisconnected()) {
                                        spawnEnchantBurst(
                                                world,
                                                player.getX(),
                                                player.getY() + 1.6,
                                                player.getZ(),
                                                40);
                                    }
                                }),
                100,
                TimeUnit.MILLISECONDS);
    }

    /** Chime for the player who just received a teleport request. */
    public static void playRequestSound(ServerPlayer player) {
        player.level()
                .playSound(
                        null,
                        player.blockPosition(),
                        net.minecraft.sounds.SoundEvents.NOTE_BLOCK_PLING.value(),
                        SoundSource.PLAYERS,
                        0.7f,
                        1.6f);
    }

    public static void playAcceptSound(ServerPlayer player) {
        player.level()
                .playSound(
                        null,
                        player.blockPosition(),
                        net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP,
                        SoundSource.PLAYERS,
                        1.0f,
                        1.0f);
    }

    public static void playDenySound(ServerPlayer player) {
        // 无音效
    }

    private static void spawnEnchantBurst(
            ServerLevel world, double centerX, double centerY, double centerZ, int count) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int i = 0; i < count; i++) {
            double theta = random.nextDouble() * 2 * Math.PI;
            double phi = random.nextDouble() * Math.PI;
            double radius = 0.5 * Math.cbrt(random.nextDouble());
            double offsetX = radius * Math.sin(phi) * Math.cos(theta);
            double offsetY = radius * Math.cos(phi);
            double offsetZ = radius * Math.sin(phi) * Math.sin(theta);
            double velocityX = (random.nextDouble() - 0.5) * 0.04;
            double velocityY = -0.04 - random.nextDouble() * 0.06;
            double velocityZ = (random.nextDouble() - 0.5) * 0.04;
            world.sendParticles(
                    ParticleTypes.ENCHANT,
                    centerX + offsetX,
                    centerY + offsetY,
                    centerZ + offsetZ,
                    1,
                    velocityX,
                    velocityY,
                    velocityZ,
                    1.0);
        }
    }
}
