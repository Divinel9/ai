package dev.aicompanion.mod.gather;

final class FoodSelfSufficiency {
    static final int CRITICAL_DAYS = 1;
    static final int WARNING_DAYS = 3;

    int evaluateSupply(int foodCount, int dailyConsumption) {
        if (dailyConsumption <= 0) {
            return Integer.MAX_VALUE;
        }
        return Math.max(0, foodCount / dailyConsumption);
    }

    String getSupplyStatus(int daysLeft) {
        if (daysLeft <= CRITICAL_DAYS) {
            return "critical";
        }
        if (daysLeft <= WARNING_DAYS) {
            return "warning";
        }
        return "stable";
    }

    boolean needsEmergencyGathering(int daysLeft) {
        return daysLeft <= 0;
    }
}
