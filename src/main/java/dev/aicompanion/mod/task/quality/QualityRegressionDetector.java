package dev.aicompanion.mod.task.quality;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

public final class QualityRegressionDetector {
    public static final int REGRESSION_WINDOW = 10;
    private static final float REGRESSION_DROP_THRESHOLD = 0.15f;

    public Optional<String> detectRegression(String taskType, List<Float> recentScores) {
        if (recentScores == null || recentScores.size() < 2) {
            return Optional.empty();
        }
        int startIndex = Math.max(0, recentScores.size() - REGRESSION_WINDOW);
        List<Float> window = recentScores.subList(startIndex, recentScores.size());
        float first = sanitize(window.get(0));
        float last = sanitize(window.get(window.size() - 1));
        float drop = first - last;
        if (drop < REGRESSION_DROP_THRESHOLD) {
            return Optional.empty();
        }
        return Optional.of("quality:regression:task=" + normalize(taskType) + ":drop=" + Math.round(drop * 100.0f));
    }

    private static float sanitize(Float value) {
        return value == null ? 0.0f : Math.max(0.0f, Math.min(1.0f, value));
    }

    private static String normalize(String taskType) {
        return taskType == null ? "unknown" : taskType.trim().toLowerCase(Locale.ROOT);
    }
}
