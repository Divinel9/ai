package dev.aicompanion.mod.memory;

public final class MemoryImportanceRecalculator {
    public ImportanceReport build(MemorySystem memorySystem) {
        if (memorySystem == null) {
            return new ImportanceReport(0, 0, "memory:importance:ranked=0:top=0");
        }
        java.util.List<MemoryEvent> ranked = memorySystem.rankByImportance(memorySystem.snapshot());
        int rankedCount = ranked.size();
        int topImportance = ranked.isEmpty() ? 0 : ranked.get(0).importance();
        String statusCode = "memory:importance:ranked=" + rankedCount
            + ":top=" + topImportance;
        return new ImportanceReport(rankedCount, topImportance, statusCode);
    }

    public record ImportanceReport(int rankedCount, int topImportance, String statusCode) {
        public ImportanceReport {
            rankedCount = Math.max(0, rankedCount);
            topImportance = Math.max(0, topImportance);
            statusCode = statusCode == null || statusCode.isBlank()
                ? "memory:importance:ranked=0:top=0"
                : statusCode;
        }
    }
}
