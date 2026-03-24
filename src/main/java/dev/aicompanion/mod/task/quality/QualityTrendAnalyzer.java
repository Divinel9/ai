package dev.aicompanion.mod.task.quality;

import java.util.List;

public final class QualityTrendAnalyzer {
    public static final int TREND_MIN_DATA_POINTS = 5;
    private static final float TREND_SIGNIFICANT_DELTA = 0.05f;

    public TrendDirection analyzeTrend(List<Float> historicalScores) {
        if (historicalScores == null || historicalScores.size() < TREND_MIN_DATA_POINTS) {
            return TrendDirection.STABLE;
        }
        int midpoint = historicalScores.size() / 2;
        float earlyAverage = average(historicalScores.subList(0, midpoint));
        float lateAverage = average(historicalScores.subList(midpoint, historicalScores.size()));
        float delta = lateAverage - earlyAverage;
        if (delta >= TREND_SIGNIFICANT_DELTA) {
            return TrendDirection.IMPROVING;
        }
        if (delta <= -TREND_SIGNIFICANT_DELTA) {
            return TrendDirection.DECLINING;
        }
        return TrendDirection.STABLE;
    }

    private static float average(List<Float> values) {
        if (values.isEmpty()) {
            return 0.0f;
        }
        float total = 0.0f;
        for (Float value : values) {
            total += value == null ? 0.0f : Math.max(0.0f, Math.min(1.0f, value));
        }
        return total / values.size();
    }
}
