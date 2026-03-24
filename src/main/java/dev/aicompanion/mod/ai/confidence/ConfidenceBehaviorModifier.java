package dev.aicompanion.mod.ai.confidence;

public final class ConfidenceBehaviorModifier {
    static final double HIGH_CONFIDENCE_THRESHOLD = 0.7D;
    static final double HIGH_CONFIDENCE_DELAY_MULTIPLIER = 0.7D;
    static final double NOVICE_SPEED = 1.0D;
    static final double INTERMEDIATE_SPEED = 1.15D;
    static final double SKILLED_SPEED = 1.3D;

    public double getDelayMultiplier(double confidence) {
        double clamped = Math.max(0.0D, Math.min(1.0D, confidence));
        return 0.8D + (1.0D - clamped) * 0.4D;
    }

    public boolean isFastMode(double confidence) {
        return confidence > HIGH_CONFIDENCE_THRESHOLD;
    }

    public double getActionDelayMultiplier(double confidence) {
        return confidence > HIGH_CONFIDENCE_THRESHOLD ? HIGH_CONFIDENCE_DELAY_MULTIPLIER : getDelayMultiplier(confidence);
    }

    public double getMasterySpeedMultiplier(String level) {
        String normalized = level == null ? "" : level.trim().toUpperCase();
        return switch (normalized) {
            case "SKILLED" -> SKILLED_SPEED;
            case "INTERMEDIATE", "APPRENTICE" -> INTERMEDIATE_SPEED;
            default -> NOVICE_SPEED;
        };
    }
}
