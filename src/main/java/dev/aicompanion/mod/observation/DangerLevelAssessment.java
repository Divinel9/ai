package dev.aicompanion.mod.observation;

public record DangerLevelAssessment(
    String level,
    int severity,
    int hostileCount,
    int hazardCount,
    int blockLight,
    boolean thundering,
    double nearestHostileDistance,
    String recommendedAction
) {
    public DangerLevelAssessment {
        level = level == null || level.isBlank() ? "low" : level;
        severity = Math.max(0, Math.min(100, severity));
        hostileCount = Math.max(0, hostileCount);
        hazardCount = Math.max(0, hazardCount);
        blockLight = Math.max(0, blockLight);
        nearestHostileDistance = Double.isFinite(nearestHostileDistance) ? Math.max(0.0D, nearestHostileDistance) : 999.0D;
        recommendedAction = recommendedAction == null || recommendedAction.isBlank() ? "monitor" : recommendedAction;
    }

    public static DangerLevelAssessment assess(int hostileCount, int hazardCount, int blockLight, boolean thundering, double nearestHostileDistance) {
        int severity = 0;
        severity += Math.min(45, Math.max(0, hostileCount) * 12);
        severity += Math.min(25, Math.max(0, hazardCount) * 8);
        severity += Math.max(0, 10 - Math.max(0, blockLight)) * 3;
        if (thundering) {
            severity += 10;
        }
        if (Double.isFinite(nearestHostileDistance)) {
            if (nearestHostileDistance <= 4.0D) {
                severity += 20;
            } else if (nearestHostileDistance <= 8.0D) {
                severity += 12;
            } else if (nearestHostileDistance <= 12.0D) {
                severity += 6;
            }
        }
        severity = Math.max(0, Math.min(100, severity));
        String level = severity >= 80 ? "critical" : (severity >= 55 ? "high" : (severity >= 25 ? "medium" : "low"));
        String action = severity >= 80 || hostileCount >= 4 ? "retreat" : (severity >= 40 ? "caution" : "monitor");
        return new DangerLevelAssessment(level, severity, hostileCount, hazardCount, blockLight, thundering, nearestHostileDistance, action);
    }

    public String summary() {
        return "level=" + this.level
            + ",severity=" + this.severity
            + ",hostiles=" + this.hostileCount
            + ",hazards=" + this.hazardCount
            + ",action=" + this.recommendedAction;
    }

    public String statusCode() {
        return "observation:danger_assessment:level=" + this.level
            + ":severity=" + this.severity
            + ":hostiles=" + this.hostileCount
            + ":hazards=" + this.hazardCount
            + ":light=" + this.blockLight
            + ":storm=" + this.thundering
            + ":nearest_hostile=" + String.format(java.util.Locale.ROOT, "%.1f", this.nearestHostileDistance)
            + ":action=" + this.recommendedAction;
    }
}
