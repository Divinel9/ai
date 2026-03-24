package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;

import java.util.EnumMap;
import java.util.Map;

/**
 * Balance multiple objectives: safety vs efficiency vs exploration vs resources.
 */
public final class MultiObjectiveOptimizer {

    private static final double DEFAULT_WEIGHT = 0.25;

    private final EnumMap<Objective, Double> weights = new EnumMap<>(Objective.class);
    private final EnumMap<Objective, Double> scores = new EnumMap<>(Objective.class);
    private String recommendation = "";

    public MultiObjectiveOptimizer() {
        for (Objective obj : Objective.values()) {
            this.weights.put(obj, DEFAULT_WEIGHT);
        }
    }

    public void setWeight(Objective objective, double weight) {
        this.weights.put(objective, Math.max(0.0, Math.min(1.0, weight)));
    }

    public String evaluate(CompanionEntity companion) {
        try {
            CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
            if (snapshot == null) {
                return "multi_obj:no_snapshot";
            }

            computeScores(snapshot, companion);
            this.recommendation = selectBestObjective();

            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "multi_obj:recommend=" + this.recommendation);
            return "multi_obj:" + this.recommendation;
        } catch (Exception e) {
            return "multi_obj:error";
        }
    }

    private void computeScores(CompanionPerceptionSnapshot snapshot, CompanionEntity companion) {
        // Safety score: high when dangerous, low when safe
        double safetyNeed = 0.0;
        if (snapshot.isCriticallyDangerous()) safetyNeed = 1.0;
        else if (snapshot.isDangerous()) safetyNeed = 0.7;
        else if (snapshot.isNight()) safetyNeed = 0.4;
        else if (snapshot.isCompanionLowHealth()) safetyNeed = 0.8;
        this.scores.put(Objective.SAFETY, safetyNeed);

        // Efficiency: based on current task progress
        double efficiency = 0.5;
        if (companion.getHealth() > companion.getMaxHealth() * 0.8F) efficiency += 0.2;
        if (!snapshot.isCompanionHungry()) efficiency += 0.1;
        this.scores.put(Objective.EFFICIENCY, efficiency);

        // Exploration: desire to explore
        double exploration = 0.3;
        if (!snapshot.isDangerous() && !snapshot.isNight()) exploration += 0.3;
        if (snapshot.isOwnerFarAway()) exploration -= 0.2;
        this.scores.put(Objective.EXPLORATION, Math.max(0.0, exploration));

        // Resources: need for resources
        double resources = 0.0;
        if (snapshot.hasNearbyResources()) resources += 0.5;
        if (snapshot.nearbyDroppedItemCount() > 0) resources += 0.3;
        if (snapshot.isCompanionHungry()) resources += 0.3;
        this.scores.put(Objective.RESOURCES, Math.min(1.0, resources));
    }

    private String selectBestObjective() {
        double bestScore = -1.0;
        Objective best = Objective.SAFETY;

        for (Map.Entry<Objective, Double> entry : this.scores.entrySet()) {
            double weighted = entry.getValue() * this.weights.getOrDefault(entry.getKey(), DEFAULT_WEIGHT);
            if (weighted > bestScore) {
                bestScore = weighted;
                best = entry.getKey();
            }
        }

        return best.name().toLowerCase();
    }

    public double getScore(Objective objective) {
        return this.scores.getOrDefault(objective, 0.0);
    }

    public double getWeightedScore(Objective objective) {
        double score = this.scores.getOrDefault(objective, 0.0);
        double weight = this.weights.getOrDefault(objective, DEFAULT_WEIGHT);
        return score * weight;
    }

    public String getRecommendation() {
        return this.recommendation;
    }

    public Map<Objective, Double> getAllScores() {
        return Map.copyOf(this.scores);
    }

    public enum Objective {
        SAFETY,
        EFFICIENCY,
        EXPLORATION,
        RESOURCES
    }
}
