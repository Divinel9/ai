package dev.aicompanion.mod.observation.autonomy;

public final class FallPreventionChecker {
    public static final int FALL_CHECK_DISTANCE = 3;
    public static final int FALL_DANGER_DEPTH = 3;
    private static final int CRITICAL_FALL_DEPTH = 23;

    public boolean checkFallDanger(int heightDiff) {
        return heightDiff >= FALL_DANGER_DEPTH;
    }

    public String emitCode(int height) {
        return emitCode("forward", height);
    }

    public String emitCode(String direction, int depth) {
        String safeDirection = direction == null || direction.isBlank() ? "forward" : direction;
        return "observation:fall_danger:direction=" + safeDirection + ":depth=" + Math.max(0, depth);
    }

    public String checkFallDanger(int dropHeight, boolean hasWaterBelow, boolean hasFeatherFalling) {
        return "observation:fall_risk:damage="
            + String.format(java.util.Locale.ROOT, "%.1f", getFallDamage(dropHeight, hasFeatherFalling))
            + ":safe_landing=" + hasWaterBelow;
    }

    public double getFallDamage(int height, boolean hasFeatherFalling) {
        if (height <= FALL_DANGER_DEPTH) {
            return 0.0D;
        }
        double damage = Math.max(0, height - FALL_DANGER_DEPTH);
        return hasFeatherFalling ? damage * 0.75D : damage;
    }

    public boolean shouldAvoidEdge(int dropHeight, double health) {
        return dropHeight >= CRITICAL_FALL_DEPTH || getFallDamage(dropHeight, false) >= health;
    }
}
