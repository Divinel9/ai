package dev.aicompanion.mod.memory.management;

import dev.aicompanion.mod.memory.MemoryEvent;
import dev.aicompanion.mod.memory.index.ImportanceRanker;
import java.util.List;

public final class MemoryCapacityManager {
    public static final int MAX_MEMORY_EVENTS = 1024;
    public static final double COMBAT_RATIO = 0.2D;
    public static final double BUILD_RATIO = 0.25D;
    public static final double SOCIAL_RATIO = 0.2D;
    public static final double EXPLORE_RATIO = 0.15D;
    public static final double OTHER_RATIO = 0.2D;
    private static final double NEAR_CAPACITY_RATIO = 0.8D;

    public MemoryCapacityManager() {}

    public static List<MemoryEvent> enforceCapacity(List<MemoryEvent> events, int maxEvents) {
        if (events == null || events.isEmpty()) {
            return List.of();
        }
        int effectiveMax = maxEvents > 0 ? maxEvents : MAX_MEMORY_EVENTS;
        List<MemoryEvent> ranked = ImportanceRanker.rankByImportance(events);
        return ranked.stream().limit(effectiveMax).toList();
    }

    public boolean isNearCapacity(int currentCount, int maxCapacity) {
        int safeMaxCapacity = Math.max(1, maxCapacity);
        return Math.max(0, currentCount) / (double) safeMaxCapacity >= NEAR_CAPACITY_RATIO;
    }

    public double getUsagePercent(int current, int max) {
        return Math.max(0, current) / (double) Math.max(1, max);
    }

    public List<MemoryEvent> evict(int countToRemove, List<MemoryEvent> events) {
        if (events == null || events.isEmpty() || countToRemove <= 0) {
            return List.copyOf(events == null ? List.of() : events);
        }
        List<MemoryEvent> ranked = ImportanceRanker.rankByImportance(events);
        return ranked.stream()
            .limit(Math.max(0, ranked.size() - countToRemove))
            .toList();
    }

    public String getCapacityStatus(int current, int max) {
        double usage = getUsagePercent(current, max);
        if (usage >= 0.95D) {
            return "CRITICAL";
        }
        if (usage >= NEAR_CAPACITY_RATIO) {
            return "WARNING";
        }
        return "NORMAL";
    }

    public int allocateByType(String eventType) {
        String normalized = eventType == null ? "" : eventType.trim().toLowerCase(java.util.Locale.ROOT);
        double ratio = switch (normalized) {
            case "combat", "hazard" -> COMBAT_RATIO;
            case "build", "evaluation", "reflection" -> BUILD_RATIO;
            case "social", "relationship_change", "player_action" -> SOCIAL_RATIO;
            case "explore", "point_of_interest", "poi" -> EXPLORE_RATIO;
            default -> OTHER_RATIO;
        };
        return Math.max(1, (int) Math.round(MAX_MEMORY_EVENTS * ratio));
    }
}
