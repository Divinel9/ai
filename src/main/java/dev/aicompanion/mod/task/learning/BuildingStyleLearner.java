package dev.aicompanion.mod.task.learning;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class BuildingStyleLearner {
    public static final float STYLE_LEARNING_DECAY = 0.9f;
    private final Map<String, Float> styleScores = new HashMap<>();

    public void recordBuildFeedback(String styleType, float satisfactionScore) {
        String normalizedStyle = normalize(styleType);
        if (normalizedStyle.isBlank()) {
            return;
        }
        float previous = this.styleScores.getOrDefault(normalizedStyle, 0.0f);
        float updated = previous * STYLE_LEARNING_DECAY + Math.max(0.0f, Math.min(1.0f, satisfactionScore));
        this.styleScores.put(normalizedStyle, updated);
    }

    public String getPreferredStyle() {
        return this.styleScores.entrySet().stream()
            .max(Comparator.<Map.Entry<String, Float>>comparingDouble(Map.Entry::getValue).thenComparing(Map.Entry::getKey))
            .map(Map.Entry::getKey)
            .orElse("");
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
