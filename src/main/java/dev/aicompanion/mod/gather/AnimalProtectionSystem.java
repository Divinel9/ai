package dev.aicompanion.mod.gather;

import java.util.Locale;

final class AnimalProtectionSystem {
    static final int MOB_THREAT_DISTANCE = 10;

    boolean detectThreat(int nearbyMobCount, double nearestMobDistance) {
        return nearbyMobCount > 0 && nearestMobDistance <= MOB_THREAT_DISTANCE;
    }

    String emitProtectionCode(String penId, String threatType) {
        return "animal:protect:pen=" + normalize(penId) + ":threat=" + normalize(threatType);
    }

    boolean shouldLockGate(boolean threatDetected) {
        return threatDetected;
    }

    String patrolPriorityCode(String animalType, boolean threatDetected) {
        return "animal:patrol:type=" + normalize(animalType) + ":priority=" + (threatDetected ? "high" : "normal");
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(Locale.ROOT);
    }
}
