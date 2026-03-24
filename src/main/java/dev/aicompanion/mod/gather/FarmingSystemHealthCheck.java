package dev.aicompanion.mod.gather;

final class FarmingSystemHealthCheck {
    static final int MAX_HEALTH_SCORE = 100;

    int calculateScore(int issueCount, int managedFields, boolean automationActive) {
        int score = MAX_HEALTH_SCORE;
        score -= Math.max(0, issueCount) * 12;
        score -= managedFields <= 0 ? 20 : 0;
        score -= automationActive ? 0 : 10;
        return Math.max(0, Math.min(MAX_HEALTH_SCORE, score));
    }

    String check(int waterSources, int lightLevel, boolean hasFence, int cropCount, int deadCrops) {
        int score = getHealthScore(waterSources, lightLevel, deadCrops, cropCount);
        String fence = hasFence ? "secured" : "open";
        return "farm:health_check:score=" + score
            + ":water=" + Math.max(0, waterSources)
            + ":light=" + Math.max(0, lightLevel)
            + ":fence=" + fence
            + ":dead=" + Math.max(0, deadCrops);
    }

    int getHealthScore(int water, int light, int dead, int total) {
        int normalizedTotal = Math.max(1, total);
        int deadPenalty = (int) Math.round((Math.max(0, dead) * 45.0D) / normalizedTotal);
        int waterPenalty = water > 0 ? 0 : 25;
        int lightPenalty = Math.max(0, 9 - Math.max(0, light)) * 3;
        return Math.max(0, Math.min(MAX_HEALTH_SCORE, MAX_HEALTH_SCORE - deadPenalty - waterPenalty - lightPenalty));
    }

    String getRecommendations(int score) {
        int normalizedScore = Math.max(0, Math.min(MAX_HEALTH_SCORE, score));
        if (normalizedScore < 40) {
            return "farm:health_recommendation:action=repair_all";
        }
        if (normalizedScore < 70) {
            return "farm:health_recommendation:action=stabilize";
        }
        return "farm:health_recommendation:action=maintain";
    }

    String emitCode(int score, int alerts) {
        return "farm:health:score=" + Math.max(0, Math.min(MAX_HEALTH_SCORE, score)) + ":alerts=" + Math.max(0, alerts);
    }
}
