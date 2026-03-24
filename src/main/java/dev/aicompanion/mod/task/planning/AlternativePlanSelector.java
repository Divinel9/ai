package dev.aicompanion.mod.task.planning;

import java.util.Comparator;
import java.util.List;

public final class AlternativePlanSelector {
    public static final float SELECTION_WEIGHT_TIME = 0.4f;
    private static final float SELECTION_WEIGHT_COST = 0.35f;
    private static final float SELECTION_WEIGHT_RISK = 0.25f;

    public PlanDag selectBest(List<PlanDag> alternatives, SelectionCriteria criteria) {
        if (alternatives == null || alternatives.isEmpty()) {
            return new PlanDag(List.of(), List.of(), "generic");
        }
        SelectionCriteria safeCriteria = criteria == null ? new SelectionCriteria(1.0f, 1.0f, 1.0f) : criteria;
        return alternatives.stream()
            .filter(alternative -> alternative != null)
            .min(Comparator.comparingDouble(alternative -> score(alternative, safeCriteria)))
            .orElse(new PlanDag(List.of(), List.of(), "generic"));
    }

    private static double score(PlanDag alternative, SelectionCriteria criteria) {
        double timeScore = alternative.nodeCount() * SELECTION_WEIGHT_TIME * criteria.timeBias();
        double costScore = alternative.edges().size() * SELECTION_WEIGHT_COST * criteria.costBias();
        double riskScore = alternative.goalType().contains("combat") ? SELECTION_WEIGHT_RISK * 2.0D * criteria.riskBias()
            : SELECTION_WEIGHT_RISK * criteria.riskBias();
        return timeScore + costScore + riskScore;
    }

    public record SelectionCriteria(float timeBias, float costBias, float riskBias) {
        public SelectionCriteria {
            timeBias = Math.max(0.1f, timeBias);
            costBias = Math.max(0.1f, costBias);
            riskBias = Math.max(0.1f, riskBias);
        }
    }
}
