package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Aggregate utility scores from multiple systems.
 * Weighted sum with normalization and top-N selection.
 */
public final class UtilityScoreAggregator {

    private static final double DEFAULT_WEIGHT = 1.0;
    private static final double EPSILON = 1e-9;

    private final Map<String, Double> weights = new LinkedHashMap<>();
    private final Map<String, Double> rawScores = new LinkedHashMap<>();
    private final Map<String, Double> normalizedScores = new LinkedHashMap<>();

    public void setWeight(String system, double weight) {
        this.weights.put(system, Math.max(0.0, weight));
    }

    public void submitScore(String system, double score) {
        this.rawScores.put(system, score);
    }

    public void clearScores() {
        this.rawScores.clear();
        this.normalizedScores.clear();
    }

    public String evaluate(CompanionEntity companion) {
        try {
            if (this.rawScores.isEmpty()) {
                return "utility:no_scores";
            }

            normalize();
            List<ScoredOption> options = computeWeightedScores();
            options.sort(Comparator.comparingDouble(ScoredOption::score).reversed());

            if (options.isEmpty()) {
                return "utility:empty";
            }

            String best = options.get(0).name();
            companion.getBehaviorSettings().setLastWorkCycleSummary("utility:best=" + best);
            return best;
        } catch (Exception e) {
            return "utility:error";
        }
    }

    public List<ScoredOption> topN(int n) {
        try {
            normalize();
            List<ScoredOption> options = computeWeightedScores();
            options.sort(Comparator.comparingDouble(ScoredOption::score).reversed());
            return options.subList(0, Math.min(n, options.size()));
        } catch (Exception e) {
            return List.of();
        }
    }

    private void normalize() {
        this.normalizedScores.clear();
        if (this.rawScores.isEmpty()) {
            return;
        }

        double min = Double.MAX_VALUE;
        double max = Double.MIN_VALUE;
        for (double v : this.rawScores.values()) {
            if (v < min) min = v;
            if (v > max) max = v;
        }

        double range = max - min;
        for (Map.Entry<String, Double> entry : this.rawScores.entrySet()) {
            double normalized = range > EPSILON ? (entry.getValue() - min) / range : 0.5;
            this.normalizedScores.put(entry.getKey(), normalized);
        }
    }

    private List<ScoredOption> computeWeightedScores() {
        List<ScoredOption> results = new ArrayList<>();
        for (Map.Entry<String, Double> entry : this.normalizedScores.entrySet()) {
            double weight = this.weights.getOrDefault(entry.getKey(), DEFAULT_WEIGHT);
            double weightedScore = entry.getValue() * weight;
            results.add(new ScoredOption(entry.getKey(), weightedScore));
        }
        return results;
    }

    public double getWeightedScore(String system) {
        double raw = this.normalizedScores.getOrDefault(system, 0.0);
        double weight = this.weights.getOrDefault(system, DEFAULT_WEIGHT);
        return raw * weight;
    }

    public Map<String, Double> getRawScores() {
        return Map.copyOf(this.rawScores);
    }

    public Map<String, Double> getNormalizedScores() {
        return Map.copyOf(this.normalizedScores);
    }

    public record ScoredOption(String name, double score) {}
}
