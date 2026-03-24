package dev.aicompanion.mod.task.learning;

import java.util.Locale;

public record GeneralizedPattern(String actionFamily, String dominantContext, float confidence, int sampleCount) {
    public GeneralizedPattern {
        actionFamily = normalize(actionFamily);
        dominantContext = normalize(dominantContext);
        confidence = Math.max(0.0f, Math.min(1.0f, confidence));
        sampleCount = Math.max(0, sampleCount);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
