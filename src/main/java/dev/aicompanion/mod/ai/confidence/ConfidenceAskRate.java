package dev.aicompanion.mod.ai.confidence;

import java.util.Random;

public final class ConfidenceAskRate {
    static final double LOW_CONFIDENCE_THRESHOLD = 0.3D;
    static final double SUGGESTION_CONFIDENCE_THRESHOLD = 0.6D;
    static final double MAX_ASK_RATE = 0.5D;

    public double getAskRate(double confidence) {
        double clamped = Math.max(0.0D, Math.min(1.0D, confidence));
        return (1.0D - clamped) * MAX_ASK_RATE;
    }

    public boolean shouldAskNow(double confidence, Random rng) {
        return (rng == null ? new Random(0L) : rng).nextDouble() < getAskRate(confidence);
    }

    public boolean shouldAskConfirmation(double confidence) {
        return confidence < LOW_CONFIDENCE_THRESHOLD;
    }

    public double getSuggestionFrequency(double confidence) {
        return confidence >= SUGGESTION_CONFIDENCE_THRESHOLD ? 2.0D : 1.0D;
    }
}
