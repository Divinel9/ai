package dev.aicompanion.mod.ai.emotion;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.util.Hand;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Idle-specific animations that play when the companion has no active task.
 * Each emotion has unique idle behaviors.
 */
public final class EmotionIdleAnimation {
    private static final int BORED_LOOK_AROUND_INTERVAL = 80;
    private static final float BORED_LOOK_RANGE = 60.0F;
    private static final int BORED_KICK_INTERVAL = 150;
    private static final double HAPPY_BOB_AMPLITUDE = 0.06D;
    private static final double HAPPY_BOB_FREQUENCY = 0.15D;
    private static final int TIRED_YAWN_INTERVAL = 200;
    private static final double TIRED_SWAY_AMPLITUDE = 2.0D;
    private static final double TIRED_SWAY_FREQUENCY = 0.03D;
    private static final double CALM_BREATHE_AMPLITUDE = 0.02D;
    private static final double CALM_BREATHE_FREQUENCY = 0.08D;

    private long tickCounter;

    public void tick(CompanionEntity entity, EmotionState emotion) {
        if (entity == null || emotion == null) {
            return;
        }
        this.tickCounter++;

        switch (emotion) {
            case BORED -> tickBoredIdle(entity);
            case HAPPY -> tickHappyIdle(entity);
            case TIRED -> tickTiredIdle(entity);
            case CALM -> tickCalmIdle(entity);
            default -> { /* other emotions handled by EmotionAnimationController */ }
        }
    }

    private void tickBoredIdle(CompanionEntity entity) {
        // Look around randomly
        if (this.tickCounter % BORED_LOOK_AROUND_INTERVAL == 0) {
            float randomYaw = (float) (ThreadLocalRandom.current().nextDouble() * BORED_LOOK_RANGE - BORED_LOOK_RANGE / 2.0D);
            entity.setBodyYaw(entity.getBodyYaw() + randomYaw);
        }
        // Kick ground
        if (this.tickCounter % BORED_KICK_INTERVAL == 0 && entity.isOnGround()) {
            entity.setVelocity(entity.getVelocity().add(0.0D, 0.08D, 0.0D));
            entity.velocityModified = true;
            entity.swingHand(Hand.MAIN_HAND);
        }
    }

    private void tickHappyIdle(CompanionEntity entity) {
        // Gentle bobbing up and down
        double bob = Math.sin(this.tickCounter * HAPPY_BOB_FREQUENCY) * HAPPY_BOB_AMPLITUDE;
        if (entity.isOnGround() && bob > 0.0D) {
            entity.setVelocity(entity.getVelocity().add(0.0D, bob, 0.0D));
            entity.velocityModified = true;
        }
    }

    private void tickTiredIdle(CompanionEntity entity) {
        // Gentle swaying
        float sway = (float) (Math.sin(this.tickCounter * TIRED_SWAY_FREQUENCY) * TIRED_SWAY_AMPLITUDE);
        entity.setBodyYaw(entity.getBodyYaw() + sway * 0.1F);

        // Occasional yawn animation
        if (this.tickCounter % TIRED_YAWN_INTERVAL == 0) {
            entity.swingHand(Hand.OFF_HAND);
        }
    }

    private void tickCalmIdle(CompanionEntity entity) {
        // Gentle breathing motion (very subtle vertical movement)
        double breathe = Math.sin(this.tickCounter * CALM_BREATHE_FREQUENCY) * CALM_BREATHE_AMPLITUDE;
        if (entity.isOnGround() && breathe > 0.0D) {
            entity.setVelocity(entity.getVelocity().add(0.0D, breathe, 0.0D));
            entity.velocityModified = true;
        }
    }

    public long getTickCounter() {
        return this.tickCounter;
    }
}
