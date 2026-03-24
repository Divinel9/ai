package dev.aicompanion.mod.observation;

public record SpawnerDetector(String mobType, int activeCount, int severity, String action) {
    public SpawnerDetector {
        mobType = ObservationAdapterSupport.normalizeToken(mobType);
        activeCount = Math.max(0, activeCount);
        severity = Math.max(0, Math.min(100, severity));
        action = action == null || action.isBlank() ? "observe" : action;
    }

    public static SpawnerDetector detect(String mobType, int activeCount, boolean hasTorches, int sightings) {
        int severity = Math.min(100, activeCount * 25 + Math.max(0, sightings) * 8);
        String action = hasTorches && activeCount > 0 ? "disable" : (severity >= 50 ? "avoid" : "observe");
        return new SpawnerDetector(mobType, activeCount, severity, action);
    }

    public String summary() {
        return "mob=" + this.mobType + ",active=" + this.activeCount + ",severity=" + this.severity + ",action=" + this.action;
    }

    public String statusCode() {
        return "observation:spawner_detector:mob=" + this.mobType
            + ":active=" + this.activeCount
            + ":severity=" + this.severity
            + ":action=" + this.action;
    }
}
