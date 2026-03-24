package dev.aicompanion.mod.task.learning;

import java.util.Comparator;
import java.util.Locale;
import java.util.Map;

public final class LearningStylePreference {
    public static final int STYLE_COUNT = 3;
    private static final String DEFAULT_STYLE = "trial";

    public String getPreferredStyle(Map<String, Float> styleEffectiveness) {
        if (styleEffectiveness == null || styleEffectiveness.isEmpty()) {
            return DEFAULT_STYLE;
        }
        return styleEffectiveness.entrySet().stream()
            .filter(entry -> normalize(entry.getKey()).equals("observation")
                || normalize(entry.getKey()).equals("instruction")
                || normalize(entry.getKey()).equals("trial"))
            .max(Comparator.<Map.Entry<String, Float>>comparingDouble(entry -> sanitize(entry.getValue()))
                .thenComparing(entry -> normalize(entry.getKey())))
            .map(entry -> normalize(entry.getKey()))
            .orElse(DEFAULT_STYLE);
    }

    private static float sanitize(Float value) {
        return value == null ? 0.0f : Math.max(0.0f, value);
    }

    private static String normalize(String styleName) {
        return styleName == null ? "" : styleName.trim().toLowerCase(Locale.ROOT);
    }
}
