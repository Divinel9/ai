package dev.aicompanion.mod.ai.emotion;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;

/**
 * Main animation controller that maps emotion states to visual animations.
 * Drives body yaw rotation, pitch changes, velocity adjustments, and particle spawning.
 */
public final class EmotionAnimationController {
    private static final int SPIN_INTERVAL = 4;
    private static final float SPIN_STEP = 45.0F;
    private static final float HEAD_DOWN_PITCH = 30.0F;
    private static final float CROUCH_PITCH = 15.0F;
    private static final float SCAN_STEP = 12.0F;
    private static final int SCAN_PERIOD = 40;
    private static final double JUMP_VELOCITY = 0.35D;
    private static final int JUMP_INTERVAL = 30;
    private static final int PARTICLE_BURST_INTERVAL = 20;
    private static final double TREMBLE_AMPLITUDE = 0.02D;
    private static final int YAWN_INTERVAL = 200;
    private static final int KICK_INTERVAL = 160;

    private long tickCounter;

    public void tick(CompanionEntity entity, EmotionState emotion) {
        if (entity == null || emotion == null) {
            return;
        }
        this.tickCounter++;
        EmotionState resolved = emotion;

        switch (resolved) {
            case HAPPY -> tickHappy(entity);
            case SAD -> tickSad(entity);
            case AFRAID -> tickAfraid(entity);
            case EXCITED -> tickExcited(entity);
            case ALERT -> tickAlert(entity);
            case BORED -> tickBored(entity);
            case TIRED -> tickTired(entity);
            default -> { /* CALM: no special animation */ }
        }
    }

    private void tickHappy(CompanionEntity entity) {
        // Periodic jumping
        if (this.tickCounter % JUMP_INTERVAL == 0 && entity.isOnGround()) {
            entity.setVelocity(entity.getVelocity().add(0.0D, JUMP_VELOCITY, 0.0D));
            entity.velocityModified = true;
        }
        // Spinning via body yaw
        if (this.tickCounter % SPIN_INTERVAL == 0) {
            entity.setBodyYaw(entity.getBodyYaw() + SPIN_STEP);
        }
        spawnParticleIfServer(entity, ParticleTypes.HEART, 60);
    }

    private void tickSad(CompanionEntity entity) {
        // Head down
        entity.setPitch(HEAD_DOWN_PITCH);
        spawnParticleIfServer(entity, ParticleTypes.FALLING_WATER, 80);
    }

    private void tickAfraid(CompanionEntity entity) {
        // Crouching posture via pitch + trembling offset
        entity.setPitch(CROUCH_PITCH);
        double tremble = (this.tickCounter % 2 == 0) ? TREMBLE_AMPLITUDE : -TREMBLE_AMPLITUDE;
        entity.setVelocity(entity.getVelocity().add(tremble, 0.0D, tremble));
        entity.velocityModified = true;
        spawnParticleIfServer(entity, ParticleTypes.SMOKE, 40);
    }

    private void tickExcited(CompanionEntity entity) {
        // Fast movement handled by EmotionMovementModifier; here we add particle bursts
        if (this.tickCounter % PARTICLE_BURST_INTERVAL == 0) {
            spawnParticleBurstIfServer(entity, ParticleTypes.FIREWORK, 5, 0.5D);
        }
        // Rapid yaw changes
        if (this.tickCounter % 3 == 0) {
            entity.setBodyYaw(entity.getBodyYaw() + 20.0F);
        }
    }

    private void tickAlert(CompanionEntity entity) {
        // Head scanning: oscillate yaw
        float offset = (float) Math.sin((this.tickCounter % SCAN_PERIOD) * Math.PI * 2.0D / SCAN_PERIOD) * SCAN_STEP;
        entity.setBodyYaw(entity.getBodyYaw() + offset * 0.5F);
        spawnParticleIfServer(entity, ParticleTypes.CRIT, 100);
    }

    private void tickBored(CompanionEntity entity) {
        // Yawning animation (arm swing as proxy)
        if (this.tickCounter % YAWN_INTERVAL == 0) {
            entity.swingHand(Hand.MAIN_HAND);
        }
        // Kicking ground (small jump)
        if (this.tickCounter % KICK_INTERVAL == 0 && entity.isOnGround()) {
            entity.setVelocity(entity.getVelocity().add(0.0D, 0.1D, 0.0D));
            entity.velocityModified = true;
        }
    }

    private void tickTired(CompanionEntity entity) {
        // Slow swaying
        float sway = (float) Math.sin(this.tickCounter * 0.05D) * 3.0F;
        entity.setBodyYaw(entity.getBodyYaw() + sway * 0.1F);
        // Occasional yawn
        if (this.tickCounter % YAWN_INTERVAL == 0) {
            entity.swingHand(Hand.OFF_HAND);
        }
    }

    private void spawnParticleIfServer(CompanionEntity entity, net.minecraft.particle.ParticleEffect particle, int interval) {
        if (this.tickCounter % interval != 0) {
            return;
        }
        if (entity.getWorld() instanceof ServerWorld serverWorld) {
            serverWorld.spawnParticles(
                particle,
                entity.getX(), entity.getY() + entity.getHeight() + 0.3D, entity.getZ(),
                1, 0.2D, 0.2D, 0.2D, 0.0D
            );
        }
    }

    private void spawnParticleBurstIfServer(CompanionEntity entity, net.minecraft.particle.ParticleEffect particle, int count, double spread) {
        if (entity.getWorld() instanceof ServerWorld serverWorld) {
            serverWorld.spawnParticles(
                particle,
                entity.getX(), entity.getY() + entity.getHeight() + 0.3D, entity.getZ(),
                count, spread, spread, spread, 0.05D
            );
        }
    }

    public long getTickCounter() {
        return this.tickCounter;
    }
}
