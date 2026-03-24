package dev.aicompanion.mod.ai.emotion;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Modifies companion movement speed and direction based on current emotion.
 */
public final class EmotionMovementModifier {
    static final double HAPPY_MULTIPLIER = 1.15D;
    static final double SAD_MULTIPLIER = 0.80D;
    static final double AFRAID_MULTIPLIER = 1.25D;
    static final double TIRED_MULTIPLIER = 0.70D;
    static final double BORED_MULTIPLIER = 0.90D;
    static final double NORMAL_MULTIPLIER = 1.0D;
    static final int BORED_DIRECTION_CHANGE_INTERVAL = 100;

    private long tickCounter;

    public double getSpeedMultiplier(EmotionState state) {
        return switch (state == null ? EmotionState.CALM : state) {
            case HAPPY -> HAPPY_MULTIPLIER;
            case SAD -> SAD_MULTIPLIER;
            case AFRAID -> AFRAID_MULTIPLIER;
            case TIRED -> TIRED_MULTIPLIER;
            case BORED -> BORED_MULTIPLIER;
            default -> NORMAL_MULTIPLIER;
        };
    }

    /**
     * Returns a speed multiplier blended with intensity (0.0 to 1.0).
     */
    public double getAdjustedMultiplier(EmotionState state, float intensity) {
        double base = getSpeedMultiplier(state);
        double clampedIntensity = Math.max(0.0F, Math.min(1.0F, intensity));
        return NORMAL_MULTIPLIER + ((base - NORMAL_MULTIPLIER) * clampedIntensity);
    }

    /**
     * For BORED state, periodically suggests random yaw offset for direction change.
     * Returns 0 if no change needed.
     */
    public float tickDirectionChange(EmotionState state) {
        this.tickCounter++;
        if (state != EmotionState.BORED) {
            return 0.0F;
        }
        if (this.tickCounter % BORED_DIRECTION_CHANGE_INTERVAL == 0) {
            return (float) (ThreadLocalRandom.current().nextDouble() * 90.0D - 45.0D);
        }
        return 0.0F;
    }

    public long getTickCounter() {
        return this.tickCounter;
    }
}
