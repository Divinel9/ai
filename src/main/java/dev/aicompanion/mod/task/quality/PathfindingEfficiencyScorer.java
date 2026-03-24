package dev.aicompanion.mod.task.quality;

public final class PathfindingEfficiencyScorer {
    public static final float PATH_EFFICIENCY_OPTIMAL = 1.2f;

    public float scorePathfinding(double directDistance, double actualDistance, int ticksSpent) {
        double safeDirectDistance = Math.max(0.1d, directDistance);
        double safeActualDistance = Math.max(safeDirectDistance, actualDistance);
        int safeTicksSpent = Math.max(1, ticksSpent);
        double pathRatio = safeDirectDistance / safeActualDistance;
        double speedFactor = safeDirectDistance / safeTicksSpent;
        return (float) Math.max(0.0d, Math.min(2.0d, pathRatio * PATH_EFFICIENCY_OPTIMAL + speedFactor));
    }
}
