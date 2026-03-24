package dev.aicompanion.mod.ai.confidence;

import dev.aicompanion.mod.ai.emotion.EmotionState;

public final class ConfidenceTracker {
    static final double INITIAL_CONFIDENCE = 0.5D;
    static final double SUCCESS_BOOST = 0.05D;
    static final double FAILURE_PENALTY = 0.1D;
    static final int CONSECUTIVE_SUCCESS_EXCITED_THRESHOLD = 5;
    static final String DISPLAY_PREFIX = "confidence:display:";

    private double confidence = INITIAL_CONFIDENCE;
    private int consecutiveSuccesses;

    public void recordSuccess() {
        this.confidence = Math.min(1.0D, this.confidence + SUCCESS_BOOST);
        this.consecutiveSuccesses++;
    }

    public void recordFailure() {
        this.confidence = Math.max(0.0D, this.confidence - FAILURE_PENALTY);
        this.consecutiveSuccesses = 0;
    }

    public double getConfidence() {
        return this.confidence;
    }

    public void restore(double value) {
        this.confidence = Math.max(0.0D, Math.min(1.0D, value));
    }

    public EmotionState checkConsecutiveSuccesses(int count) {
        return count >= CONSECUTIVE_SUCCESS_EXCITED_THRESHOLD ? EmotionState.EXCITED : EmotionState.CALM;
    }

    public EmotionState checkConsecutiveSuccesses() {
        return checkConsecutiveSuccesses(this.consecutiveSuccesses);
    }

    public String getConfidenceDisplayCode() {
        if (this.confidence >= 0.8D) {
            return DISPLAY_PREFIX + "high";
        }
        if (this.confidence <= 0.3D) {
            return DISPLAY_PREFIX + "low";
        }
        return DISPLAY_PREFIX + "medium";
    }
}
