package dev.aicompanion.mod.task.learning;

import java.util.Locale;
import java.util.Set;

public final class NegativeFeedbackDetector {
    public static final int CANCEL_REPEAT_THRESHOLD = 3;
    public static final int NEGATIVE_KEYWORD_COUNT = 5;
    public static final boolean ATTACK_FEEDBACK_ENABLED = true;
    private static final Set<String> NEGATIVE_PATTERNS = Set.of(
        "fail",
        "failed",
        "abort",
        "cancel",
        "blocked"
    );

    public boolean isNegative(String statusCode) {
        String normalized = normalize(statusCode);
        return !normalized.isBlank() && NEGATIVE_PATTERNS.stream().anyMatch(normalized::contains);
    }

    public double scoreFeedback(String statusCode, int cancelCount, int damageEvents, boolean attackDetected) {
        double score = isNegative(statusCode) ? 0.4D : 0.0D;
        if (cancelCount >= CANCEL_REPEAT_THRESHOLD) {
            score += 0.3D;
        }
        score += Math.min(0.2D, Math.max(0, damageEvents) * 0.05D);
        if (ATTACK_FEEDBACK_ENABLED && attackDetected) {
            score += 0.1D;
        }
        return Math.max(0.0D, Math.min(1.0D, score));
    }

    private static String normalize(String statusCode) {
        return statusCode == null ? "" : statusCode.trim().toLowerCase(Locale.ROOT);
    }
}
