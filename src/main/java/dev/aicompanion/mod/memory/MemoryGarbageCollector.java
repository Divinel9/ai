package dev.aicompanion.mod.memory;

public final class MemoryGarbageCollector {
    public String build(MemorySystem memorySystem) {
        int candidates = memorySystem == null ? 0 : (int) memorySystem.snapshot().stream().filter(event -> event.importance() <= 1).count();
        int duplicates = memorySystem == null ? 0 : Math.max(0, memorySystem.getTotalCount() - memorySystem.snapshot().stream().map(MemoryEvent::summary).distinct().toList().size());
        return "memory:garbage_collector:candidates=" + candidates + ":duplicates=" + duplicates + ":total=" + (memorySystem == null ? 0 : memorySystem.getTotalCount());
    }
}
