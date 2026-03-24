package dev.aicompanion.mod.task.learning;

import java.util.Map;

public final class CompetencySelfAssessor {
    public static final int SKILL_CATEGORIES = 10;
    public static final int COMPETENCY_HISTORY_SIZE = 30;
    public static final double MASTERY_THRESHOLD = 0.9D;
    private static final int EXPERT_THRESHOLD = 75;
    private static final int COMPETENT_THRESHOLD = 45;

    public CompetencyReport selfAssess(Map<String, Integer> skillLevels) {
        return selfAssess(skillLevels, Map.of(), Map.of());
    }

    public CompetencyReport selfAssess(
        Map<String, Integer> skillLevels,
        Map<String, ? extends Number> successRates,
        Map<String, ? extends Number> efficiencyScores
    ) {
        if (skillLevels == null || skillLevels.isEmpty()) {
            return new CompetencyReport(0, 0, 0, "learning:competency:overall=novice:avg=0");
        }
        double normalizedAverage = skillLevels.entrySet().stream()
            .mapToDouble(entry -> {
                Number sr = successRates == null ? null : successRates.get(entry.getKey());
                Number es = efficiencyScores == null ? null : efficiencyScores.get(entry.getKey());
                return competencyScore(
                    entry.getValue(),
                    sr == null ? null : sr.doubleValue(),
                    es == null ? null : es.doubleValue()
                );
            })
            .average()
            .orElse(0.0D);
        int averageLevel = (int) Math.round(skillLevels.values().stream().mapToInt(Integer::intValue).average().orElse(0.0D));
        long masteredSkills = skillLevels.entrySet().stream()
            .filter(entry -> {
                Number sr = successRates == null ? null : successRates.get(entry.getKey());
                Number es = efficiencyScores == null ? null : efficiencyScores.get(entry.getKey());
                return competencyScore(entry.getValue(), sr == null ? null : sr.doubleValue(), es == null ? null : es.doubleValue()) >= MASTERY_THRESHOLD;
            })
            .count();
        String overall = overallLabel(averageLevel);
        return new CompetencyReport(
            averageLevel,
            (int) masteredSkills,
            skillLevels.size(),
            "learning:competency:overall=" + overall + ":avg=" + averageLevel
        );
    }

    private static double competencyScore(Integer level, Double successRate, Double efficiencyScore) {
        double levelScore = Math.max(0.0D, Math.min(1.0D, (level == null ? 0 : level) / 100.0D));
        double normalizedSuccess = successRate == null ? levelScore : Math.max(0.0D, Math.min(1.0D, successRate));
        double normalizedEfficiency = efficiencyScore == null ? levelScore : Math.max(0.0D, Math.min(1.0D, efficiencyScore));
        return (levelScore * 0.45D) + (normalizedSuccess * 0.35D) + (normalizedEfficiency * 0.20D);
    }

    private static String overallLabel(int averageLevel) {
        if (averageLevel >= EXPERT_THRESHOLD) {
            return "expert";
        }
        if (averageLevel >= COMPETENT_THRESHOLD) {
            return "competent";
        }
        return "novice";
    }

    public record CompetencyReport(int averageLevel, int masteredSkills, int trackedSkills, String statusCode) {
        public CompetencyReport {
            averageLevel = Math.max(0, averageLevel);
            masteredSkills = Math.max(0, masteredSkills);
            trackedSkills = Math.max(0, trackedSkills);
            statusCode = statusCode == null ? "" : statusCode;
        }
    }
}
