package dev.aicompanion.mod.task.quality;

import java.util.Locale;

public final class ResponseQualityScorer {
    public static final int RESPONSE_TIME_MAX_TICKS = 100;

    public float scoreResponse(String statusCode, long responseTimeTicks, boolean wasRelevant) {
        long safeResponseTimeTicks = Math.max(0L, responseTimeTicks);
        float timeliness = 1.0f - Math.min(1.0f, safeResponseTimeTicks / (float) RESPONSE_TIME_MAX_TICKS);
        float relevance = wasRelevant ? 1.0f : 0.3f;
        float signalBonus = normalize(statusCode).contains("success") ? 0.1f : 0.0f;
        return Math.max(0.0f, Math.min(1.0f, timeliness * 0.5f + relevance * 0.5f + signalBonus));
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
