package dev.aicompanion.mod.task.analysis;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.planning.PlanDag;
import net.minecraft.server.world.ServerWorld;

public final class PlanRiskAssessor {
    public static final double RISK_ACCEPTABLE_THRESHOLD = 0.4D;
    private static final double COMPLEXITY_WEIGHT = 0.20D;
    private static final double WEATHER_WEIGHT = 0.15D;
    private static final double ENVIRONMENT_WEIGHT = 0.50D;
    private static final double HEALTH_WEIGHT = 0.15D;

    public RiskAssessment assessRisk(PlanDag dag, CompanionEntity companion, ServerWorld world) {
        if (dag == null) {
            return new RiskAssessment(0.0D, false, "empty_plan");
        }
        double complexityRisk = new PlanComplexityScorer().scoreComplexity(dag) / 100.0D;
        double weatherRisk = world != null && world.isThundering() ? 1.0D : world != null && world.isRaining() ? 0.5D : 0.0D;
        double environmentRisk = dag.goalType().contains("nether") ? 1.0D : dag.goalType().contains("combat") ? 0.8D : 0.2D;
        double healthRisk = 0.0D;
        if (companion != null && companion.getMaxHealth() > 0.0F) {
            healthRisk = 1.0D - (companion.getHealth() / companion.getMaxHealth());
        }
        double totalRisk = Math.min(
            1.0D,
            complexityRisk * COMPLEXITY_WEIGHT
                + weatherRisk * WEATHER_WEIGHT
                + environmentRisk * ENVIRONMENT_WEIGHT
                + healthRisk * HEALTH_WEIGHT
        );
        boolean acceptable = totalRisk <= RISK_ACCEPTABLE_THRESHOLD;
        String dominantFactor = environmentRisk >= weatherRisk && environmentRisk >= complexityRisk ? "environment"
            : weatherRisk >= complexityRisk ? "weather"
            : "complexity";
        return new RiskAssessment(totalRisk, acceptable, dominantFactor);
    }

    public record RiskAssessment(double riskScore, boolean acceptable, String dominantFactor) {
        public RiskAssessment {
            riskScore = Math.max(0.0D, Math.min(1.0D, riskScore));
            dominantFactor = dominantFactor == null || dominantFactor.isBlank() ? "unknown" : dominantFactor;
        }
    }
}
