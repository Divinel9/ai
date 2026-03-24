package dev.aicompanion.mod.task.quality;

import java.util.Map;

public final class QualityScoreAggregator {
    public static final int AGGREGATE_MIN_SUBSCORE_COUNT = 3;

    public float aggregateScore(Map<String, Float> subScores, Map<String, Float> weights) {
        if (subScores == null || subScores.size() < AGGREGATE_MIN_SUBSCORE_COUNT) {
            return 0.0f;
        }
        Map<String, Float> safeWeights = weights == null ? Map.of() : weights;
        float weightedTotal = 0.0f;
        float weightSum = 0.0f;
        for (Map.Entry<String, Float> entry : subScores.entrySet()) {
            float score = sanitize(entry.getValue());
            float weight = Math.max(0.0f, safeWeights.getOrDefault(entry.getKey(), 1.0f));
            weightedTotal += score * weight;
            weightSum += weight;
        }
        return weightSum <= 0.0f ? 0.0f : weightedTotal / weightSum;
    }

    private static float sanitize(Float value) {
        return value == null ? 0.0f : Math.max(0.0f, Math.min(1.0f, value));
    }
}
