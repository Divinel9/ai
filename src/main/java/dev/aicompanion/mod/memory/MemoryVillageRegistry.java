package dev.aicompanion.mod.memory;

public final class MemoryVillageRegistry {
    public String build(MemorySystem memorySystem) {
        int villages = MemoryAdvancedReportSupport.countByTokens(memorySystem, "village", "villager");
        int positions = MemoryAdvancedReportSupport.uniquePositions(memorySystem, "village", "villager");
        int poi = memorySystem == null ? 0 : memorySystem.findPointsOfInterest("shelter").size();
        return "memory:village_registry:mentions=" + villages + ":positions=" + positions + ":poi=" + poi;
    }
}
