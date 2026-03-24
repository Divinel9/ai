package dev.aicompanion.mod.combat;

public final class CombatVisibilityChecker {
    public VisibilityState check(double distance, int obstacleCount, boolean targetInvisible, boolean darkness) {
        boolean visible = obstacleCount == 0 && !targetInvisible && !darkness;
        double clarity = visible ? Math.max(0.1D, 1.0D - distance / 40.0D) : 0.0D;
        return new VisibilityState(visible, clarity, visible ? "direct" : "blocked");
    }

    public record VisibilityState(boolean visible, double clarity, String reason) {
    }
}
