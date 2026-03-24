package dev.aicompanion.mod.ai.emotion;

import dev.aicompanion.mod.ai.personality.PersonalityType;

public final class EmotionSensitivityConfig {
    static final double DEFAULT_SENSITIVITY = 1.0D;
    static final double MIN_SENSITIVITY = 0.0D;
    static final double MAX_SENSITIVITY = 2.0D;
    static final double BRAVE_SENSITIVITY = 0.7D;
    static final double CAUTIOUS_SENSITIVITY = 1.3D;
    static final double CURIOUS_SENSITIVITY = 1.0D;
    static final double LOYAL_SENSITIVITY = 1.1D;

    private double sensitivity = DEFAULT_SENSITIVITY;

    public void setSensitivity(double level) {
        this.sensitivity = Math.max(MIN_SENSITIVITY, Math.min(MAX_SENSITIVITY, level));
    }

    public double getSensitivity() {
        return this.sensitivity;
    }

    public double adjustByPersonality(PersonalityType personality) {
        double adjusted = switch (personality == null ? PersonalityType.CURIOUS : personality) {
            case BRAVE -> BRAVE_SENSITIVITY;
            case CAUTIOUS -> CAUTIOUS_SENSITIVITY;
            case CURIOUS -> CURIOUS_SENSITIVITY;
            case LOYAL -> LOYAL_SENSITIVITY;
        };
        setSensitivity(adjusted);
        return this.sensitivity;
    }
}
