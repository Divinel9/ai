package dev.aicompanion.mod.combat;

public final class NightCombatModifier {
    private static final long NIGHT_START_TICKS = 13_000L;
    private static final long NIGHT_END_TICKS = 23_000L;
    private static final double NIGHT_SCAN_RANGE_MULTIPLIER = 1.5D;
    private static final int NIGHT_SCAN_INTERVAL_DIVISOR = 2;
    private static final double NIGHT_RANGE_REDUCTION = 0.8D;
    private static final double TORCH_RELIEF = 0.15D;
    private static final float BRIGHT_MOON_THRESHOLD = 0.8F;

    private NightCombatModifier() {
    }

    public static boolean isNight(long worldTimeTicks) {
        long dayTime = Math.floorMod(worldTimeTicks, 24_000L);
        return dayTime >= NIGHT_START_TICKS && dayTime <= NIGHT_END_TICKS;
    }

    public static double adjustedScanRange(double baseScanRange, boolean isNight) {
        return isNight ? baseScanRange * NIGHT_SCAN_RANGE_MULTIPLIER : baseScanRange;
    }

    public static int adjustedScanInterval(int baseInterval, boolean isNight) {
        if (!isNight) {
            return baseInterval;
        }
        return Math.max(1, baseInterval / NIGHT_SCAN_INTERVAL_DIVISOR);
    }

    public static CombatNightAdjustment modifyCombat(boolean isNight, boolean hasTorches, float moonBrightness) {
        if (!isNight) {
            return new CombatNightAdjustment(1.0D, false, "combat.night.none");
        }
        double rangeMultiplier = NIGHT_RANGE_REDUCTION + (hasTorches ? TORCH_RELIEF : 0.0D);
        boolean warnMoon = moonBrightness >= BRIGHT_MOON_THRESHOLD;
        String statusCode = warnMoon ? "combat.night.full_moon" : "combat.night.caution";
        return new CombatNightAdjustment(rangeMultiplier, warnMoon, statusCode);
    }

    public record CombatNightAdjustment(double rangeMultiplier, boolean warnMoonMobs, String statusCode) {
    }
}
