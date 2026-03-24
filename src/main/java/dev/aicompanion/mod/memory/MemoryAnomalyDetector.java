package dev.aicompanion.mod.memory;

public final class MemoryAnomalyDetector {
    public String build(MemorySystem memorySystem) {
        int anomalies = memorySystem == null ? 0 : (int) memorySystem.snapshot().stream().filter(event -> event.importance() >= 4 && event.summary().length() < 24).count();
        return "memory:anomaly_detector:anomalies=" + anomalies + ":latest=" + MemoryAdvancedReportSupport.latestSummary(memorySystem);
    }
}
