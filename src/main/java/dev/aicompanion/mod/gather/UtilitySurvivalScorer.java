package dev.aicompanion.mod.gather;

final class UtilitySurvivalScorer {
    int score(double health, int foodLevel, int armorPoints, boolean hasShelter, int toolCount) {
        int shelterScore = hasShelter ? 20 : 0;
        double weighted = Math.max(0.0D, health) * 2.0D
            + Math.max(0, foodLevel) * 2.5D
            + Math.max(0, armorPoints) * 1.5D
            + shelterScore
            + Math.min(20, Math.max(0, toolCount) * 2);
        return Math.max(0, Math.min(100, (int) Math.round(weighted)));
    }

    String getCategory(int score) {
        int safeScore = Math.max(0, score);
        if (safeScore < 20) {
            return "critical";
        }
        if (safeScore < 40) {
            return "poor";
        }
        if (safeScore < 60) {
            return "fair";
        }
        if (safeScore < 80) {
            return "good";
        }
        return "excellent";
    }

    String getWeakestArea(double health, int food, int armor) {
        double healthScore = Math.max(0.0D, health);
        int safeFood = Math.max(0, food);
        int safeArmor = Math.max(0, armor);
        if (healthScore <= safeFood && healthScore <= safeArmor) {
            return "health";
        }
        if (safeFood <= safeArmor) {
            return "food";
        }
        return "armor";
    }

    String emitCode(int score, String category) {
        return "survival:score=" + Math.max(0, Math.min(100, score)) + ":category=" + (category == null || category.isBlank() ? "fair" : category);
    }

    int score(int health, int food, int equipment, int base, int resources) {
        double weighted = Math.max(0, health) * 0.25D
            + Math.max(0, food) * 0.25D
            + Math.max(0, equipment) * 0.20D
            + Math.max(0, base) * 0.15D
            + Math.max(0, resources) * 0.15D;
        return Math.max(0, Math.min(100, (int) Math.round(weighted)));
    }

    String emitCode(int score) {
        return "survival:score=" + Math.max(0, Math.min(100, score));
    }
}
