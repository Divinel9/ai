package dev.aicompanion.mod.memory;

import java.util.Map;

public final class MemoryVisualizationData {
    public VisualizationReport build(MemorySystem memorySystem) {
        if (memorySystem == null) {
            return new VisualizationReport(0, 0, "memory:visualization:types=0:stats=0");
        }
        Map<String, Integer> distribution = memorySystem.getTypeDistribution();
        Map<String, Object> stats = memorySystem.generateMemoryStats();
        String statusCode = "memory:visualization:types=" + distribution.size()
            + ":stats=" + stats.size();
        return new VisualizationReport(distribution.size(), stats.size(), statusCode);
    }

    public record VisualizationReport(int typeCount, int statCount, String statusCode) {
        public VisualizationReport {
            typeCount = Math.max(0, typeCount);
            statCount = Math.max(0, statCount);
            statusCode = statusCode == null || statusCode.isBlank()
                ? "memory:visualization:types=0:stats=0"
                : statusCode;
        }
    }
}
