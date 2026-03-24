package dev.aicompanion.mod.memory.management;

import dev.aicompanion.mod.memory.MemoryEvent;
import java.util.List;

public final class MemoryHealthChecker {
    public static final long STALE_EVENT_THRESHOLD = 168000L;
    public static final double HEALTH_WARNING_THRESHOLD = 0.8D;
    private int lastTotalMemories;
    private int lastTypeBuckets;
    private double lastAverageImportance;
    private int lastLinkCount;

    public MemoryHealthChecker() {}

    public static String checkHealth(List<MemoryEvent> events, long currentTick) {
        if (events == null || events.isEmpty()) {
            return "memory:health:good:events=0";
        }
        double averageImportance = events.stream().mapToInt(MemoryEvent::importance).average().orElse(0.0D);
        long stale = events.stream().filter(event -> currentTick - event.gameTime() > STALE_EVENT_THRESHOLD).count();
        double staleRatio = stale / (double) events.size();
        String grade = events.size() > 900 || staleRatio > 0.5D || averageImportance < 1.0D ? "needs_cleanup" : "good";
        return "memory:health:" + grade + ":events=" + events.size() + ":stale=" + stale;
    }

    public String checkHealth(int totalMemories, int corruptedCount, long lastCleanupAge) {
        double corruptionRate = getCorruptionRate(corruptedCount, totalMemories);
        if (corruptionRate >= 0.2D || lastCleanupAge > STALE_EVENT_THRESHOLD) {
            return "CRITICAL";
        }
        if (corruptionRate > 0.0D || lastCleanupAge > STALE_EVENT_THRESHOLD / 2L) {
            return "DEGRADED";
        }
        return "HEALTHY";
    }

    public double getCorruptionRate(int corrupted, int total) {
        return Math.max(0, corrupted) / (double) Math.max(1, total);
    }

    public String recommend(String healthStatus) {
        String normalized = healthStatus == null ? "" : healthStatus.toUpperCase(java.util.Locale.ROOT);
        return switch (normalized) {
            case "CRITICAL" -> "memory:health:recommend=rebuild_index";
            case "DEGRADED" -> "memory:health:recommend=run_cleanup";
            default -> "memory:health:recommend=maintain";
        };
    }

    public void capture(List<MemoryEvent> events, int linkCount) {
        List<MemoryEvent> safeEvents = events == null ? List.of() : events;
        this.lastTotalMemories = safeEvents.size();
        this.lastTypeBuckets = (int) safeEvents.stream().map(MemoryEvent::type).distinct().count();
        this.lastAverageImportance = safeEvents.stream().mapToInt(MemoryEvent::importance).average().orElse(0.0D);
        this.lastLinkCount = Math.max(0, linkCount);
    }

    public String checkHealth() {
        double load = this.lastTotalMemories <= 0 ? 0.0D : Math.min(1.0D, this.lastTotalMemories / 1024.0D);
        String grade = load >= HEALTH_WARNING_THRESHOLD || this.lastAverageImportance <= 1.0D ? "warning" : "good";
        return "memory:health:" + grade
            + ":total=" + this.lastTotalMemories
            + ":types=" + this.lastTypeBuckets
            + ":avg_importance=" + String.format(java.util.Locale.ROOT, "%.2f", this.lastAverageImportance)
            + ":links=" + this.lastLinkCount;
    }
}
