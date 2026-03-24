package dev.aicompanion.mod.memory;

import java.util.Set;

public final class MemoryResourceHotspot {
    private static final Set<String> RESOURCES = Set.of("diamond", "iron", "gold", "coal", "redstone", "lapis", "emerald", "quartz", "wood", "crop");

    public String build(MemorySystem memorySystem) {
        String top = MemoryAdvancedReportSupport.topToken(memorySystem, RESOURCES);
        String hotspot = MemoryAdvancedReportSupport.busiestBucket(memorySystem, RESOURCES.toArray(String[]::new));
        int mentions = MemoryAdvancedReportSupport.countByTokens(memorySystem, RESOURCES.toArray(String[]::new));
        return "memory:resource_hotspot:mentions=" + mentions + ":hotspot=" + hotspot + ":top=" + top;
    }
}
