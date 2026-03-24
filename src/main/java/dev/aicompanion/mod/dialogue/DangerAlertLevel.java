package dev.aicompanion.mod.dialogue;

public enum DangerAlertLevel {
    CAUTION,
    WARNING,
    DANGER;

    static final int WARNING_HOSTILE_THRESHOLD = 3;
    static final int DANGER_HOSTILE_THRESHOLD = 5;
    static final double WARNING_HEALTH_THRESHOLD = 0.50D;
    static final double DANGER_HEALTH_THRESHOLD = 0.30D;

    public static DangerAlertLevel classify(int hostileCount, double playerHealthPct, double distanceToThreat) {
        if (hostileCount >= DANGER_HOSTILE_THRESHOLD || playerHealthPct < DANGER_HEALTH_THRESHOLD) {
            return DANGER;
        }
        if (hostileCount >= WARNING_HOSTILE_THRESHOLD || playerHealthPct <= WARNING_HEALTH_THRESHOLD || distanceToThreat < 6.0D) {
            return WARNING;
        }
        return CAUTION;
    }

    public String statusCode() {
        return "dialogue:danger:" + name().toLowerCase();
    }
}
