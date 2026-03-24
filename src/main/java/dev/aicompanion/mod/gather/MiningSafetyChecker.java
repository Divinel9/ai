package dev.aicompanion.mod.gather;

public final class MiningSafetyChecker {
    public SafetyPlan assess(boolean lavaRisk, boolean gravelRisk, boolean waterRisk, int nearbyHazards) {
        int riskScore = 0;
        riskScore += lavaRisk ? 50 : 0;
        riskScore += gravelRisk ? 20 : 0;
        riskScore += waterRisk ? 15 : 0;
        riskScore += Math.max(0, nearbyHazards) * 5;
        String level = riskScore >= 50 ? "high" : riskScore >= 20 ? "medium" : "low";
        String statusCode = "gather:mining:safety:level=" + level
            + ":lava=" + lavaRisk
            + ":gravel=" + gravelRisk
            + ":water=" + waterRisk
            + ":hazards=" + Math.max(0, nearbyHazards);
        return new SafetyPlan(level, riskScore, statusCode);
    }

    public record SafetyPlan(String level, int riskScore, String statusCode) {
        public SafetyPlan {
            level = level == null || level.isBlank() ? "low" : level;
            riskScore = Math.max(0, riskScore);
            statusCode = statusCode == null || statusCode.isBlank()
                ? "gather:mining:safety:level=low:lava=false:gravel=false:water=false:hazards=0"
                : statusCode;
        }
    }
}
