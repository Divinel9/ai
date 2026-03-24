package dev.aicompanion.mod.observation.report;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Locale;

public final class CompanionStatusReport {
    public static final int STATUS_REPORT_INTERVAL = 200;
    private static final double BROADCAST_RANGE = 32.0D;
    private static final int STATUS_DATA_MAX_SIZE = 10;
    private static final int RUN_INTERVAL = 100;
    private static final int CACHE_VALID_TICKS = 100;
    private long lastReportTick = Long.MIN_VALUE;
    private String cachedReport = "observation:companion_status:unavailable";

    public String generateReport(CompanionEntity companion) {
        long tick = companion == null || companion.getWorld() == null ? 0L : companion.getWorld().getTime();
        if (!shouldRun(tick) && tick - this.lastReportTick <= CACHE_VALID_TICKS) {
            return this.cachedReport;
        }
        if (companion == null) {
            return "observation:companion_status:unavailable";
        }
        int foodLevel = companion.getPerceptionSnapshot() == null
            ? 0
            : Math.max(0, companion.getPerceptionSnapshot().companionFoodLevel());
        int emptySlots = 36 - usedSlots(companion.getBehaviorSettings().getLastInventorySummary());
        this.lastReportTick = tick;
        this.cachedReport = "observation:companion_status:hp="
            + String.format(Locale.ROOT, "%.1f", companion.getHealth())
            + ":food=" + foodLevel
            + ":empty_slots=" + Math.max(0, emptySlots)
            + ":pos=" + companion.getBlockX() + "," + companion.getBlockY() + "," + companion.getBlockZ();
        return this.cachedReport;
    }

    public boolean shouldRun(long tick) {
        return Math.floorMod(tick, RUN_INTERVAL) == 0L;
    }

    public boolean shouldBroadcast(long tick, double playerDistance) {
        return tick >= 0L
            && tick % STATUS_REPORT_INTERVAL == 0L
            && playerDistance >= 0.0D
            && playerDistance <= BROADCAST_RANGE;
    }

    public java.util.List<String> trimStatusData(java.util.List<String> values) {
        if (values == null || values.isEmpty()) {
            return java.util.List.of();
        }
        return values.stream()
            .filter(value -> value != null && !value.isBlank())
            .limit(STATUS_DATA_MAX_SIZE)
            .toList();
    }

    private int usedSlots(String summary) {
        if (summary == null || summary.isBlank() || "empty".equalsIgnoreCase(summary.trim())) {
            return 0;
        }
        return (int) java.util.regex.Pattern.compile("(\\d+)x([^,]+)").matcher(summary).results().count();
    }
}
