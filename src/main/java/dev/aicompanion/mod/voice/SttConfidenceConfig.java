package dev.aicompanion.mod.voice;

public final class SttConfidenceConfig {
    static final double DEFAULT_STT_MIN_CONFIDENCE = 0.6D;

    public double getMinConfidence() {
        String value = System.getenv("STT_MIN_CONFIDENCE");
        if (value == null || value.isBlank()) {
            return DEFAULT_STT_MIN_CONFIDENCE;
        }
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException ignored) {
            return DEFAULT_STT_MIN_CONFIDENCE;
        }
    }

    public boolean passes(double confidence) {
        return confidence >= getMinConfidence();
    }
}
