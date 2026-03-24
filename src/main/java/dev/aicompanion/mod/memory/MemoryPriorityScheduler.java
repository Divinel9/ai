package dev.aicompanion.mod.memory;

public final class MemoryPriorityScheduler {
    public PriorityReport build(MemorySystem memorySystem) {
        if (memorySystem == null) {
            return new PriorityReport(0, "none", "memory:priority:count=0:top=none");
        }
        java.util.List<MemoryEvent> ranked = memorySystem.rankByImportance(memorySystem.snapshot());
        String top = ranked.isEmpty() ? "none" : ranked.get(0).id();
        String statusCode = "memory:priority:count=" + ranked.size()
            + ":top=" + top;
        return new PriorityReport(ranked.size(), top, statusCode);
    }

    public record PriorityReport(int rankedCount, String topId, String statusCode) {
        public PriorityReport {
            rankedCount = Math.max(0, rankedCount);
            topId = topId == null || topId.isBlank() ? "none" : topId;
            statusCode = statusCode == null || statusCode.isBlank()
                ? "memory:priority:count=0:top=none"
                : statusCode;
        }
    }
}
