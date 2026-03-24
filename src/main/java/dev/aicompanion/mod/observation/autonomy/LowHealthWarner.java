package dev.aicompanion.mod.observation.autonomy;

import java.util.Locale;
import java.util.Optional;

public final class LowHealthWarner {
    public static final double WARNING_THRESHOLD = 0.3D;
    private static final double LOW_THRESHOLD = 0.50D;
    private static final double CRITICAL_THRESHOLD = 0.15D;
    private static final int RUN_INTERVAL = 20;
    private static final int OFFSET = 10;
    private static final int CACHE_VALID_TICKS = 20;
    private long lastWarnTick = Long.MIN_VALUE / 2;
    private Optional<String> cachedWarning = Optional.empty();

    public Optional<String> check(double healthPct) {
        return healthPct < WARNING_THRESHOLD
            ? Optional.of("observation:low_health:" + String.format(Locale.ROOT, "%.2f", Math.max(0.0D, healthPct)))
            : Optional.empty();
    }

    public Optional<String> check(double healthPct, long tick) {
        if (!shouldRun(tick) && tick - this.lastWarnTick <= CACHE_VALID_TICKS) {
            return this.cachedWarning;
        }
        this.lastWarnTick = Math.max(0L, tick);
        this.cachedWarning = healthPct < WARNING_THRESHOLD
            ? Optional.of("observation:low_health:" + String.format(Locale.ROOT, "%.2f", Math.max(0.0D, healthPct)))
            : Optional.empty();
        return this.cachedWarning;
    }

    public double checkHealth(double health, double maxHealth) {
        double safeMax = Math.max(1.0D, maxHealth);
        return Math.max(0.0D, Math.min(1.0D, health / safeMax));
    }

    public String getWarningLevel(double healthPercent) {
        double safe = Math.max(0.0D, Math.min(1.0D, healthPercent));
        if (safe < CRITICAL_THRESHOLD) {
            return "observation:health_warning:level=critical";
        }
        if (safe < WARNING_THRESHOLD) {
            return "observation:health_warning:level=medium";
        }
        if (safe < LOW_THRESHOLD) {
            return "observation:health_warning:level=low";
        }
        return "observation:health_warning:level=normal";
    }

    public String shouldHeal(double healthPercent, boolean hasFood, boolean hasPotion) {
        double safe = Math.max(0.0D, Math.min(1.0D, healthPercent));
        String action = hasPotion && safe < WARNING_THRESHOLD
            ? "potion"
            : hasFood && safe < LOW_THRESHOLD
                ? "food"
                : "none";
        return "observation:heal_recommendation:action=" + action + ":level=" + getWarningLevel(safe).substring("observation:health_warning:level=".length());
    }

    public boolean shouldRun(long tick) {
        return Math.floorMod(tick - OFFSET, RUN_INTERVAL) == 0L;
    }
}
