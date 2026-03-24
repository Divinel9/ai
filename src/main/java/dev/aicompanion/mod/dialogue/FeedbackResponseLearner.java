package dev.aicompanion.mod.dialogue;

import java.util.HashMap;
import java.util.Map;

public final class FeedbackResponseLearner {
    private final Map<String, Integer> scores = new HashMap<>();

    public LearningState learn(String responseKey, String feedback, boolean positive) {
        String key = responseKey == null || responseKey.isBlank() ? "default" : responseKey;
        int delta = positive ? 1 : -1;
        int updated = this.scores.getOrDefault(key, 0) + delta;
        this.scores.put(key, updated);
        return new LearningState(key, feedback == null ? "" : feedback, updated);
    }

    public record LearningState(String responseKey, String feedback, int score) {
    }
}
