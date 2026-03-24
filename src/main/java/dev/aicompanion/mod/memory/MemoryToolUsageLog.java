package dev.aicompanion.mod.memory;

import java.util.Set;

public final class MemoryToolUsageLog {
    private static final Set<String> TOOLS = Set.of("pickaxe", "axe", "shovel", "hoe", "sword", "shears", "fishing_rod");

    public String build(MemorySystem memorySystem) {
        int uses = MemoryAdvancedReportSupport.countByTokens(memorySystem, TOOLS.toArray(String[]::new));
        String top = MemoryAdvancedReportSupport.topToken(memorySystem, TOOLS);
        return "memory:tool_usage:uses=" + uses + ":top=" + top + ":latest=" + MemoryAdvancedReportSupport.latestSummary(memorySystem, TOOLS.toArray(String[]::new));
    }
}
