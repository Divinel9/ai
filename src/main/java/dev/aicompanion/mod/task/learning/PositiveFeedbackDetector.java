package dev.aicompanion.mod.task.learning;

import java.util.Locale;
import java.util.Set;

public final class PositiveFeedbackDetector {
    public static final double GIFT_DETECT_RANGE = 3.0D;
    public static final double PAT_DETECT_RANGE = 2.0D;
    public static final int PRAISE_KEYWORDS_COUNT = 5;
    private static final Set<String> POSITIVE_PATTERNS = Set.of(
        "success",
        "complete",
        "completed",
        "ok",
        "accepted",
        "affirmed"
    );

    public boolean isPositive(String statusCode) {
        String normalized = normalize(statusCode);
        return !normalized.isBlank() && POSITIVE_PATTERNS.stream().anyMatch(normalized::contains);
    }

    public double scoreFeedback(String statusCode, int giftCount, int praiseCount, boolean patInteraction) {
        double score = isPositive(statusCode) ? 0.4D : 0.0D;
        score += Math.min(0.3D, Math.max(0, giftCount) * 0.1D);
        score += Math.min(0.2D, Math.max(0, praiseCount) * 0.05D);
        if (patInteraction) {
            score += 0.1D;
        }
        return Math.max(0.0D, Math.min(1.0D, score));
    }

    private static String normalize(String statusCode) {
        return statusCode == null ? "" : statusCode.trim().toLowerCase(Locale.ROOT);
    }
}
