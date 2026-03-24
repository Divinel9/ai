package dev.aicompanion.mod.memory;

import java.util.Comparator;
import java.util.List;

public final class MemoryCapacityManager {
    public static final int MAX_MEMORIES = 500;
    public static final int MAX_MEMORY_EVENTS = 1024;
    public static final double CLEANUP_TRIGGER_PCT = 0.9D;
    public static final double CLEANUP_TARGET_PCT = 0.7D;

    private final MemoryImportanceScorer importanceScorer = new MemoryImportanceScorer();

    public boolean checkCapacity(int currentSize, int maxSize) {
        if (currentSize <= 0 || maxSize <= 0) {
            return false;
        }
        return currentSize >= Math.round(maxSize * CLEANUP_TRIGGER_PCT);
    }

    public List<MemoryEvent> cleanup(List<MemoryEvent> memories, double targetUsage) {
        if (memories == null || memories.isEmpty()) {
            return List.of();
        }
        int retainCount = Math.max(1, (int) Math.round(memories.size() * Math.max(0.0D, Math.min(1.0D, targetUsage))));
        return memories.stream()
            .sorted(Comparator
                .comparingDouble((MemoryEvent event) -> this.importanceScorer.scoreImportance(event))
                .reversed()
                .thenComparingLong(MemoryEvent::gameTime))
            .limit(retainCount)
            .sorted(Comparator.comparingLong(MemoryEvent::gameTime))
            .toList();
    }

    public String getCapacityStatus(int current, int max) {
        double usage = max <= 0 ? 0.0D : (double) Math.max(0, current) / max;
        if (usage >= 0.95D) {
            return "CRITICAL";
        }
        if (usage >= CLEANUP_TRIGGER_PCT) {
            return "WARNING";
        }
        return "NORMAL";
    }

    public List<MemoryEvent> enforceCapacity(List<MemoryEvent> memories) {
        if (memories == null || memories.isEmpty()) {
            return List.of();
        }
        return memories.stream()
            .sorted(Comparator
                .comparingDouble((MemoryEvent event) -> this.importanceScorer.computeImportance(event))
                .reversed()
                .thenComparingLong(MemoryEvent::gameTime))
            .limit(MAX_MEMORY_EVENTS)
            .sorted(Comparator.comparingLong(MemoryEvent::gameTime))
            .toList();
    }
}
