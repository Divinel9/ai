package dev.aicompanion.mod.task.quality;

import java.util.Map;

public final class OverallQualityScore {
    public static final int OVERALL_EXCELLENT_THRESHOLD = 80;
    private static final int PERCENT_SCALE = 100;

    public int calculateOverall(Map<String, Float> allScores) {
        if (allScores == null || allScores.isEmpty()) {
            return 0;
        }
        float aggregated = new QualityScoreAggregator().aggregateScore(allScores, Map.of());
        return Math.max(0, Math.min(PERCENT_SCALE, Math.round(aggregated * PERCENT_SCALE)));
    }
}
