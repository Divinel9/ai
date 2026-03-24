package dev.aicompanion.mod.gather;

public final class MiningEfficiencyAnalyzer {
    public EfficiencyPlan analyze(int corridorLength, int oreMatches, boolean replaceSoon, boolean inventoryPressured) {
        int score = 40 + Math.min(30, Math.max(0, oreMatches) * 6) + Math.min(20, Math.max(0, corridorLength) / 4);
        if (replaceSoon) {
            score -= 20;
        }
        if (inventoryPressured) {
            score -= 15;
        }
        int safeScore = Math.max(0, Math.min(100, score));
        String grade = safeScore >= 75 ? "high" : safeScore >= 50 ? "medium" : "low";
        String statusCode = "gather:mining:efficiency:score=" + safeScore
            + ":grade=" + grade
            + ":replace=" + replaceSoon
            + ":inventory=" + inventoryPressured;
        return new EfficiencyPlan(safeScore, grade, statusCode);
    }

    public record EfficiencyPlan(int score, String grade, String statusCode) {
        public EfficiencyPlan {
            score = Math.max(0, Math.min(100, score));
            grade = grade == null || grade.isBlank() ? "low" : grade;
            statusCode = statusCode == null || statusCode.isBlank()
                ? "gather:mining:efficiency:score=0:grade=low:replace=false:inventory=false"
                : statusCode;
        }
    }
}
