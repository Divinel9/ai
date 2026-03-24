package dev.aicompanion.mod.task.quality;

import java.util.List;
import java.util.Locale;

public final class PlayerSatisfactionInferrer {
    public static final float SATISFACTION_BASELINE = 0.5f;
    private static final List<String> POSITIVE_MARKERS = List.of("success", "complete", "ok", "affirmed");
    private static final List<String> NEGATIVE_MARKERS = List.of("fail", "error", "blocked", "cancel");

    public float inferSatisfaction(List<String> recentStatusCodes, float taskCompletionRate) {
        float score = SATISFACTION_BASELINE + (Math.max(0.0f, Math.min(1.0f, taskCompletionRate)) - 0.5f) * 0.6f;
        if (recentStatusCodes != null) {
            for (String statusCode : recentStatusCodes) {
                String normalized = normalize(statusCode);
                if (POSITIVE_MARKERS.stream().anyMatch(normalized::contains)) {
                    score += 0.05f;
                }
                if (NEGATIVE_MARKERS.stream().anyMatch(normalized::contains)) {
                    score -= 0.08f;
                }
            }
        }
        return Math.max(0.0f, Math.min(1.0f, score));
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
