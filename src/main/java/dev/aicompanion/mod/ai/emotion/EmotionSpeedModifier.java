package dev.aicompanion.mod.ai.emotion;

public final class EmotionSpeedModifier {
    static final double NORMAL_SPEED_MULTIPLIER = 1.0D;
    static final double TIRED_SPEED_MULTIPLIER = 0.8D;
    static final double AFRAID_SPEED_MULTIPLIER = 1.3D;
    static final double EXCITED_SPEED_MULTIPLIER = 1.1D;
    static final double ALERT_SPEED_MULTIPLIER = 1.15D;
    static final double HAPPY_SPEED_MULTIPLIER = 1.05D;
    static final double SAD_SPEED_MULTIPLIER = 0.9D;
    static final double BORED_SPEED_MULTIPLIER = 0.95D;

    public double getSpeedMultiplier(EmotionState state) {
        return switch (state == null ? EmotionState.CALM : state) {
            case TIRED -> TIRED_SPEED_MULTIPLIER;
            case AFRAID -> AFRAID_SPEED_MULTIPLIER;
            case EXCITED -> EXCITED_SPEED_MULTIPLIER;
            case ALERT -> ALERT_SPEED_MULTIPLIER;
            case HAPPY -> HAPPY_SPEED_MULTIPLIER;
            case SAD -> SAD_SPEED_MULTIPLIER;
            case BORED -> BORED_SPEED_MULTIPLIER;
            default -> NORMAL_SPEED_MULTIPLIER;
        };
    }

    public double getAdjustedMultiplier(EmotionState state, float intensity) {
        double base = getSpeedMultiplier(state);
        double clampedIntensity = Math.max(0.0F, Math.min(1.0F, intensity));
        return NORMAL_SPEED_MULTIPLIER + ((base - NORMAL_SPEED_MULTIPLIER) * clampedIntensity);
    }
}
