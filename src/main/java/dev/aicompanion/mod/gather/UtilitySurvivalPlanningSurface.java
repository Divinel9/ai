package dev.aicompanion.mod.gather;

final class UtilitySurvivalPlanningSurface {
    private UtilitySurvivalPlanningSurface() {
    }

    static String selectActionStatus(
        String explorationStatus,
        String potionStockStatus,
        String brewingStatus,
        String phantomStatus,
        String xpBankStatus,
        String cullStatus
    ) {
        return firstNonBlank(
            explorationStatus,
            potionStockStatus,
            brewingStatus,
            phantomStatus,
            xpBankStatus,
            cullStatus
        );
    }

    static String selectRecoveryStatus(
        String foodStorageStatus,
        String foodSharingStatus,
        String qualityFoodStatus,
        String respawnStatus,
        String dailyRoutineStatus,
        String weeklyPlannerStatus,
        String seasonStatus,
        String multiBaseStatus,
        String learnerStatus,
        String scoreStatus,
        String skillStatus,
        String briefingStatus,
        String integratorStatus,
        String selfSufficiencyStatus,
        String managerStatus
    ) {
        return firstNonBlank(
            foodStorageStatus,
            foodSharingStatus,
            qualityFoodStatus,
            respawnStatus,
            dailyRoutineStatus,
            weeklyPlannerStatus,
            seasonStatus,
            multiBaseStatus,
            learnerStatus,
            scoreStatus,
            skillStatus,
            briefingStatus,
            integratorStatus,
            selfSufficiencyStatus,
            managerStatus
        );
    }

    private static String firstNonBlank(String... values) {
        if (values == null) {
            return "";
        }
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "";
    }
}
