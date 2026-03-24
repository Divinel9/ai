package dev.aicompanion.mod.memory.stats;

import dev.aicompanion.mod.memory.MemoryEvent;
import dev.aicompanion.mod.memory.MemorySystem;
import dev.aicompanion.mod.memory.management.MemoryHealthChecker;
import java.util.Map;
import java.util.stream.Collectors;

public final class MemoryStatistics {
    private MemoryStatistics() {
    }

    public static Map<String, Integer> getTypeDistribution(MemorySystem memorySystem) {
        if (memorySystem == null) {
            return Map.of();
        }
        return memorySystem.snapshot().stream()
            .collect(Collectors.toMap(
                event -> event.type().name().toLowerCase(java.util.Locale.ROOT),
                event -> 1,
                Integer::sum
            ));
    }

    public static int getTotalCount(MemorySystem memorySystem) {
        return memorySystem == null ? 0 : memorySystem.snapshot().size();
    }

    public static double getAverageImportance(MemorySystem memorySystem) {
        if (memorySystem == null || memorySystem.snapshot().isEmpty()) {
            return 0.0D;
        }
        return memorySystem.snapshot().stream().mapToInt(MemoryEvent::importance).average().orElse(0.0D);
    }

    public static long getOldestEventAge(MemorySystem memorySystem, long currentTick) {
        if (memorySystem == null || memorySystem.snapshot().isEmpty()) {
            return 0L;
        }
        long oldestTick = memorySystem.snapshot().stream().mapToLong(MemoryEvent::gameTime).min().orElse(currentTick);
        return Math.max(0L, currentTick - oldestTick);
    }

    public static double getAccessFrequency(MemorySystem memorySystem) {
        if (memorySystem == null || memorySystem.snapshot().isEmpty()) {
            return 0.0D;
        }
        return memorySystem.snapshot().stream()
            .mapToInt(memorySystem::referenceCount)
            .average()
            .orElse(0.0D);
    }

    public static String getHealthReport(MemorySystem memorySystem) {
        if (memorySystem == null) {
            return "memory:health:good:events=0";
        }
        long currentTick = memorySystem.snapshot().stream().mapToLong(MemoryEvent::gameTime).max().orElse(0L);
        return MemoryHealthChecker.checkHealth(memorySystem.snapshot(), currentTick);
    }
}
