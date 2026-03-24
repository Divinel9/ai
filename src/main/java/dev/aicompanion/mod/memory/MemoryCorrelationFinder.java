package dev.aicompanion.mod.memory;

public final class MemoryCorrelationFinder {
    public String build(MemorySystem memorySystem) {
        int resource = MemoryAdvancedReportSupport.countByTokens(memorySystem, "diamond", "iron", "crop", "wood");
        int danger = MemoryAdvancedReportSupport.countByTokens(memorySystem, "danger", "hazard", "combat", "lava");
        int build = MemoryAdvancedReportSupport.countByTokens(memorySystem, "build:", "placed", "structure");
        int pairings = Math.min(resource, danger) + Math.min(build, resource);
        return "memory:correlation_finder:resource=" + resource + ":danger=" + danger + ":build=" + build + ":pairings=" + pairings;
    }
}
