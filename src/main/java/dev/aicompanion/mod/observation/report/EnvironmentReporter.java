package dev.aicompanion.mod.observation.report;

import java.util.Objects;

public final class EnvironmentReporter {
    private static final int RUN_INTERVAL = 100;
    private static final int OFFSET = 10;
    private static final int CACHE_VALID_TICKS = 100;
    private long lastReportTick = Long.MIN_VALUE;
    private String cachedReport = "observation:environment:weather=clear:time=day:biome=unknown";

    public String report(String weather, long timeOfDay, String biome) {
        return "observation:environment:weather="
            + normalize(weather, "clear")
            + ":time="
            + getTimePhase(timeOfDay)
            + ":biome="
            + normalize(biome, "unknown");
    }

    public boolean hasChanged(String previous, String current) {
        return !Objects.equals(previous, current);
    }

    public String getTimePhase(long timeOfDay) {
        long normalized = Math.floorMod(timeOfDay, 24000L);
        if (normalized < 1000L) {
            return "dawn";
        }
        if (normalized < 12000L) {
            return "day";
        }
        if (normalized < 13000L) {
            return "dusk";
        }
        return "night";
    }

    private String normalize(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    public String reportCached(String weather, long timeOfDay, String biome, long tick) {
        if (!shouldRun(tick) && tick - this.lastReportTick <= CACHE_VALID_TICKS) {
            return this.cachedReport;
        }
        this.lastReportTick = Math.max(0L, tick);
        this.cachedReport = report(weather, timeOfDay, biome);
        return this.cachedReport;
    }

    public boolean shouldRun(long tick) {
        return Math.floorMod(tick - OFFSET, RUN_INTERVAL) == 0L;
    }
}
