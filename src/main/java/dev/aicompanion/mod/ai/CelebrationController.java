package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;

/**
 * Celebrate wow moments with particle bursts, special dialogue,
 * jump animations, and sound effects.
 */
public final class CelebrationController {
    private static final int CELEBRATION_DURATION = 60;
    private static final int JUMP_INTERVAL = 10;
    private static final int COOLDOWN = 200;

    private int celebrationTicks;
    private int cooldown;
    private String currentCelebration = "";

    public String celebrate(CompanionEntity companion, String momentType) {
        try {
            if (companion == null || momentType == null || momentType.isBlank()) {
                return "celebration:error:invalid_input";
            }
            if (cooldown > 0) return "celebration:cooldown:" + cooldown;
            currentCelebration = momentType;
            celebrationTicks = CELEBRATION_DURATION;
            cooldown = COOLDOWN;
            spawnParticleBurst(companion);
            companion.getBehaviorSettings().setLastWorkCycleSummary("celebration:" + momentType);
            return "celebration:started:" + momentType;
        } catch (Exception e) {
            return "celebration:error:" + e.getMessage();
        }
    }

    public void tick(CompanionEntity companion) {
        try {
            if (cooldown > 0) cooldown--;
            if (celebrationTicks <= 0) return;
            celebrationTicks--;
            if (companion == null) return;
            if (celebrationTicks % JUMP_INTERVAL == 0) {
                companion.setVelocity(companion.getVelocity().add(0, 0.3, 0));
                companion.velocityModified = true;
            }
            if (celebrationTicks % 20 == 0) {
                spawnParticleBurst(companion);
            }
            if (celebrationTicks <= 0) {
                currentCelebration = "";
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[CelebrationController] {}", e.getMessage());
        }
    }

    public boolean isCelebrating() {
        return celebrationTicks > 0;
    }

    public String statusCode() {
        return "celebration:active=" + isCelebrating() + ":type=" + currentCelebration;
    }

    private void spawnParticleBurst(CompanionEntity companion) {
        try {
            if (!(companion.getWorld() instanceof ServerWorld serverWorld)) return;
            double x = companion.getX();
            double y = companion.getY() + companion.getHeight() + 0.5;
            double z = companion.getZ();
            serverWorld.spawnParticles(ParticleTypes.HAPPY_VILLAGER, x, y, z, 8, 0.5, 0.5, 0.5, 0.1);
            serverWorld.spawnParticles(ParticleTypes.FIREWORK, x, y, z, 5, 0.4, 0.4, 0.4, 0.05);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[CelebrationController] {}", e.getMessage());
        }
    }
}
