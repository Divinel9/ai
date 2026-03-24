package dev.aicompanion.mod.memory;

import java.util.Set;

public final class MemoryPlayerBuildStyle {
    private static final Set<String> STYLES = Set.of("rustic", "modern", "medieval", "fort", "tower", "garden", "bridge", "stone", "wood", "brick");

    public String build(MemorySystem memorySystem) {
        int buildEvents = MemoryAdvancedReportSupport.typeCount(memorySystem, MemoryEventType.BUILD) + MemoryAdvancedReportSupport.countByTokens(memorySystem, "build:");
        String style = MemoryAdvancedReportSupport.topToken(memorySystem, STYLES);
        return "memory:player_build_style:events=" + buildEvents + ":style=" + style + ":latest=" + MemoryAdvancedReportSupport.latestSummary(memorySystem, "build:");
    }
}
