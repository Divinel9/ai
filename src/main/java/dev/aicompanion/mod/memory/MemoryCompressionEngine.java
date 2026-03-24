package dev.aicompanion.mod.memory;

public final class MemoryCompressionEngine {
    public CompressionReport build(MemorySystem memorySystem) {
        if (memorySystem == null) {
            return new CompressionReport(0, "none", "memory:compression:count=0:latest=none");
        }
        java.util.List<MemoryEvent> compressed = memorySystem.snapshot().stream()
            .sorted(java.util.Comparator.comparingLong(MemoryEvent::gameTime).reversed())
            .limit(20)
            .toList();
        String latest = compressed.isEmpty() ? "none" : compressed.get(0).summary();
        String statusCode = "memory:compression:count=" + compressed.size()
            + ":latest=" + latest;
        return new CompressionReport(compressed.size(), latest, statusCode);
    }

    public record CompressionReport(int count, String latest, String statusCode) {
        public CompressionReport {
            count = Math.max(0, count);
            latest = latest == null || latest.isBlank() ? "none" : latest;
            statusCode = statusCode == null || statusCode.isBlank()
                ? "memory:compression:count=0:latest=none"
                : statusCode;
        }
    }
}
