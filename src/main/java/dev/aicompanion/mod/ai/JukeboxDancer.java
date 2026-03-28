package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Dance near jukeboxes. Detects playing jukebox, performs dance animation,
 * expresses happiness, invites player to dance.
 */
public final class JukeboxDancer {
    private static final int DANCE_CHECK_INTERVAL = 40;
    private static final int JUMP_INTERVAL = 15;
    private static final double JUKEBOX_RANGE = 8.0;
    private static final int SPIN_INTERVAL = 20;

    private boolean dancing;
    private int danceTicks;
    private int checkCooldown;
    private boolean invitedPlayer;

    public String onJukeboxDetected(CompanionEntity companion, boolean playing) {
        try {
            if (companion == null) return "dance:error:no_companion";
            if (!playing) {
                if (dancing) {
                    dancing = false;
                    danceTicks = 0;
                    invitedPlayer = false;
                    return "dance:stopped:music_ended";
                }
                return "dance:no_music";
            }
            if (!dancing) {
                dancing = true;
                danceTicks = 0;
                invitedPlayer = false;
                companion.getBehaviorSettings().setLastWorkCycleSummary("dance:started");
                return "dance:started";
            }
            return "dance:already_dancing";
        } catch (Exception e) {
            return "dance:error:" + e.getMessage();
        }
    }

    public void tick(CompanionEntity companion) {
        try {
            if (!dancing || companion == null) return;
            danceTicks++;

            if (danceTicks % JUMP_INTERVAL == 0) {
                companion.setVelocity(companion.getVelocity().add(0, 0.25, 0));
                companion.velocityModified = true;
            }

            if (danceTicks % SPIN_INTERVAL == 0) {
                float yaw = companion.getYaw() + 45.0f;
                companion.setYaw(yaw % 360.0f);
            }

            if (danceTicks % 30 == 0 && companion.getWorld() instanceof ServerWorld serverWorld) {
                serverWorld.spawnParticles(ParticleTypes.NOTE,
                    companion.getX(), companion.getY() + companion.getHeight() + 0.5, companion.getZ(),
                    1, 0.3, 0.2, 0.3, 0.0);
            }

            if (!invitedPlayer && danceTicks >= 60) {
                invitedPlayer = true;
                companion.getBehaviorSettings().setLastWorkCycleSummary("dance:invite_player");
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[JukeboxDancer] Swallowed exception", ignored);
        }
    }

    public boolean isDancing() {
        return dancing;
    }

    public String statusCode() {
        return "dance:active=" + dancing + ":ticks=" + danceTicks;
    }
}
