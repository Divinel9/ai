package dev.aicompanion.mod.memory;

public final class MemoryChestContentCache {
    public String build(MemorySystem memorySystem) {
        int chestEvents = MemoryAdvancedReportSupport.countByTokens(memorySystem, "chest", "container", "barrel");
        int categories = MemoryAdvancedReportSupport.countByTokens(memorySystem, "memory:chest:category=");
        int poi = memorySystem == null ? 0 : memorySystem.findPointsOfInterest("container").size();
        return "memory:chest_cache:events=" + chestEvents + ":categories=" + categories + ":poi=" + poi;
    }
}
