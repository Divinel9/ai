package dev.aicompanion.mod.gather;

public final class MiningDangerZoneMapper {
    public DangerPlan map(int hazardCount, boolean lavaRisk, boolean waterRisk, boolean gravelRisk, boolean caveOpen) {
        int zones = Math.max(0, hazardCount) + (caveOpen ? 1 : 0);
        String level = lavaRisk ? "critical" : hazardCount >= 3 || waterRisk ? "high" : gravelRisk || caveOpen ? "medium" : "low";
        String statusCode = "gather:mining:danger:zones=" + zones
            + ":level=" + level
            + ":cave=" + caveOpen;
        return new DangerPlan(zones, level, statusCode);
    }

    public record DangerPlan(int zones, String level, String statusCode) {
        public DangerPlan {
            zones = Math.max(0, zones);
            level = level == null || level.isBlank() ? "low" : level;
            statusCode = statusCode == null || statusCode.isBlank()
                ? "gather:mining:danger:zones=0:level=low:cave=false"
                : statusCode;
        }
    }
}
