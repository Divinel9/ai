package dev.aicompanion.mod.ai.emotion;

public final class EmotionPerformanceModifier {
    static final double HAPPY_PERFORMANCE = 1.1D;
    static final double SAD_PERFORMANCE = 0.85D;
    static final double EXCITED_PERFORMANCE = 1.15D;
    static final double TIRED_PERFORMANCE = 0.75D;

    public double getPerformanceModifier(EmotionState emotion) {
        return switch (emotion == null ? EmotionState.CALM : emotion) {
            case HAPPY -> HAPPY_PERFORMANCE;
            case SAD -> SAD_PERFORMANCE;
            case EXCITED -> EXCITED_PERFORMANCE;
            case TIRED -> TIRED_PERFORMANCE;
            case AFRAID -> 0.9D;
            default -> 1.0D;
        };
    }
}
