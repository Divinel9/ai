package dev.aicompanion.mod.task.learning;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class RewardReinforcer {
    static final double REWARD_BOOST = 1.2D;
    static final double PENALTY_FACTOR = 0.8D;
    public static final double POSITIVE_REINFORCEMENT = 0.2D;
    public static final double NEGATIVE_REINFORCEMENT = -0.15D;
    public static final double FEEDBACK_DECAY = 0.01D;
    static final double DEFAULT_WEIGHT = 1.0D;
    private final Map<String, Double> weights = new HashMap<>();
    private final Map<String, Double> feedbackBias = new HashMap<>();

    public void onSuccess(String actionId) {
        String normalized = normalize(actionId);
        if (!normalized.isBlank()) {
            this.weights.put(normalized, getWeight(normalized) * REWARD_BOOST);
        }
    }

    public void onFailure(String actionId) {
        String normalized = normalize(actionId);
        if (!normalized.isBlank()) {
            this.weights.put(normalized, getWeight(normalized) * PENALTY_FACTOR);
        }
    }

    public double getWeight(String actionId) {
        String normalized = normalize(actionId);
        return Math.max(0.1D, this.weights.getOrDefault(normalized, DEFAULT_WEIGHT) + this.feedbackBias.getOrDefault(normalized, 0.0D));
    }

    public void onPositiveFeedback(String actionId) {
        applyFeedback(actionId, POSITIVE_REINFORCEMENT);
    }

    public void onNegativeFeedback(String actionId) {
        applyFeedback(actionId, NEGATIVE_REINFORCEMENT);
    }

    public void decayFeedback() {
        this.feedbackBias.replaceAll((ignored, value) -> {
            double decayed = value > 0.0D ? value - FEEDBACK_DECAY : value + FEEDBACK_DECAY;
            return Math.abs(decayed) < FEEDBACK_DECAY ? 0.0D : decayed;
        });
    }

    public double feedbackBias(String actionId) {
        return this.feedbackBias.getOrDefault(normalize(actionId), 0.0D);
    }

    private void applyFeedback(String actionId, double delta) {
        String normalized = normalize(actionId);
        if (normalized.isBlank()) {
            return;
        }
        this.feedbackBias.merge(normalized, delta, Double::sum);
    }

    private static String normalize(String actionId) {
        return actionId == null ? "" : actionId.trim().toLowerCase(Locale.ROOT);
    }
}
