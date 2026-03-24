package dev.aicompanion.mod.memory;

public final class MemoryClusterAnalyzer {
    public ClusterReport build(MemorySystem memorySystem) {
        if (memorySystem == null) {
            return new ClusterReport(0, 0, "memory:cluster:types=0:associations=0");
        }
        java.util.Map<String, Integer> typeDistribution = memorySystem.getTypeDistribution();
        int associationFamilies = memorySystem.getAssociations("diamond").size()
            + memorySystem.getAssociations("iron").size()
            + memorySystem.getAssociations("coal").size();
        String statusCode = "memory:cluster:types=" + typeDistribution.size()
            + ":associations=" + associationFamilies;
        return new ClusterReport(typeDistribution.size(), associationFamilies, statusCode);
    }

    public record ClusterReport(int typeFamilies, int associationFamilies, String statusCode) {
        public ClusterReport {
            typeFamilies = Math.max(0, typeFamilies);
            associationFamilies = Math.max(0, associationFamilies);
            statusCode = statusCode == null || statusCode.isBlank()
                ? "memory:cluster:types=0:associations=0"
                : statusCode;
        }
    }
}
