package dev.aicompanion.mod.combat;

public final class CombatAmbushDetector {
    private static final double CLOSE_AMBUSH_DISTANCE = 6.0D;
    private static final double REAR_ANGLE_THRESHOLD = 110.0D;

    public AmbushPlan analyze(
        int recentDangerSounds,
        int unseenNearbyHostiles,
        double nearestUnseenDistance,
        double rearThreatAngle,
        boolean ownerOutOfSight
    ) {
        boolean rearThreat = rearThreatAngle >= REAR_ANGLE_THRESHOLD;
        boolean closeUnseenThreat = unseenNearbyHostiles > 0 && nearestUnseenDistance <= CLOSE_AMBUSH_DISTANCE;
        boolean soundPressure = recentDangerSounds >= 2;
        boolean shouldWarn = closeUnseenThreat || rearThreat || soundPressure;
        String summaryCode = shouldWarn
            ? "combat:ambush:warn:sounds=" + recentDangerSounds + ":hidden=" + unseenNearbyHostiles
            : "combat:ambush:clear";
        boolean shouldReposition = shouldWarn && (rearThreat || ownerOutOfSight);
        return new AmbushPlan(shouldWarn, shouldReposition, summaryCode);
    }

    public record AmbushPlan(boolean shouldWarn, boolean shouldReposition, String summaryCode) {
    }
}
