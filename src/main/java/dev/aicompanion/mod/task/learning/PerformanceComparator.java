package dev.aicompanion.mod.task.learning;

import java.util.Locale;

public final class PerformanceComparator {
    public static final long COMPARISON_INTERVAL_TICKS = 24000L;
    private static final int NO_CHANGE_THRESHOLD = 0;

    public ComparisonResult compare(String skillName, int currentLevel, int previousLevel, long intervalTicks) {
        int safeCurrentLevel = Math.max(0, currentLevel);
        int safePreviousLevel = Math.max(0, previousLevel);
        long safeIntervalTicks = Math.max(1L, intervalTicks);
        int delta = safeCurrentLevel - safePreviousLevel;
        float ratePerDay = delta * (COMPARISON_INTERVAL_TICKS / (float) safeIntervalTicks);
        String trend = trendFor(delta);
        String statusCode = "learning:compare:skill="
            + normalize(skillName)
            + ":trend="
            + trend
            + ":delta="
            + delta
            + ":rate="
            + Math.round(ratePerDay * 100.0f);
        return new ComparisonResult(delta, ratePerDay, trend, statusCode);
    }

    private static String trendFor(int delta) {
        if (delta > NO_CHANGE_THRESHOLD) {
            return "improving";
        }
        if (delta < NO_CHANGE_THRESHOLD) {
            return "declining";
        }
        return "stable";
    }

    private static String normalize(String skillName) {
        return skillName == null ? "unknown" : skillName.trim().toLowerCase(Locale.ROOT);
    }

    public record ComparisonResult(int delta, float ratePerDay, String trend, String statusCode) {
        public ComparisonResult {
            trend = trend == null ? "stable" : trend;
            statusCode = statusCode == null ? "" : statusCode;
        }
    }
}
