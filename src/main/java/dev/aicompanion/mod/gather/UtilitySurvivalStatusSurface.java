package dev.aicompanion.mod.gather;

final class UtilitySurvivalStatusSurface {
    private UtilitySurvivalStatusSurface() {
    }

    static String selectSupplyStatus(
        String foodSecurityStatus,
        String emergencySourceStatus,
        String stockTargetStatus,
        String reserveStatus,
        String autoEatStatus,
        String hungerResponseStatus,
        String resourceAlertStatus
    ) {
        return firstNonBlank(
            foodSecurityStatus,
            emergencySourceStatus,
            stockTargetStatus,
            reserveStatus,
            autoEatStatus,
            hungerResponseStatus,
            resourceAlertStatus
        );
    }

    static String selectThreatAndPreparationStatus(
        String primaryThreatStatus,
        String hostileProtocolStatus,
        String dimensionPrepStatus,
        String waterBucketStatus,
        String thirstStatus,
        String temperatureStatus
    ) {
        return firstNonBlank(
            primaryThreatStatus,
            hostileProtocolStatus,
            dimensionPrepStatus,
            waterBucketStatus,
            thirstStatus,
            temperatureStatus
        );
    }

    static String selectUrgentStatus(
        String deathPreventionStatus,
        String evacuationStatus,
        String emergencyKitStatus,
        String supplyStatus,
        String threatAndPreparationStatus,
        String shelterUrgencyStatus,
        String nightSurvivalStatus,
        String respawnStatus,
        String safeReturnStatus, String extraStatus
    ) {
        return firstNonBlank(
            deathPreventionStatus,
            evacuationStatus,
            emergencyKitStatus,
            supplyStatus,
            threatAndPreparationStatus,
            shelterUrgencyStatus,
            nightSurvivalStatus,
            respawnStatus,
            safeReturnStatus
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
