package dev.aicompanion.mod.task.quality;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ImprovementSuggestionEngine {
    public static final int MAX_SUGGESTIONS = 5;
    private static final float LOW_SCORE_THRESHOLD = 0.70f;

    public List<String> suggestImprovements(Map<String, Float> scores, Map<String, Float> baseline) {
        Map<String, Float> deviations = new BaselineComparisonEngine().compareToBaseline(scores, baseline);
        List<Map.Entry<String, Float>> ordered = new ArrayList<>(deviations.entrySet());
        ordered.sort(Comparator.comparing(Map.Entry<String, Float>::getValue));
        List<String> suggestions = new ArrayList<>();
        for (Map.Entry<String, Float> entry : ordered) {
            float score = sanitize(scores == null ? null : scores.get(entry.getKey()));
            if (entry.getValue() >= 0.0f && score >= LOW_SCORE_THRESHOLD) {
                continue;
            }
            suggestions.add(
                "quality:suggestion:metric="
                    + normalize(entry.getKey())
                    + ":delta="
                    + Math.round(entry.getValue())
                    + ":score="
                    + Math.round(score * 100.0f)
            );
            if (suggestions.size() >= MAX_SUGGESTIONS) {
                break;
            }
        }
        return List.copyOf(suggestions);
    }

    private static float sanitize(Float value) {
        return value == null ? 0.0f : Math.max(0.0f, Math.min(1.0f, value));
    }

    private static String normalize(String value) {
        return value == null ? "unknown" : value.trim().toLowerCase(Locale.ROOT);
    }
}
