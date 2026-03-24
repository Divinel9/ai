package dev.aicompanion.mod.memory;

import java.util.Set;

public final class MemoryStructureAtlas {
    private static final Set<String> STRUCTURES = Set.of("village", "temple", "mineshaft", "stronghold", "portal", "fort", "tower", "bridge", "dungeon", "shipwreck");

    public String build(MemorySystem memorySystem) {
        int mentions = MemoryAdvancedReportSupport.countByTokens(memorySystem, STRUCTURES.toArray(String[]::new));
        int positions = MemoryAdvancedReportSupport.uniquePositions(memorySystem, STRUCTURES.toArray(String[]::new));
        String top = MemoryAdvancedReportSupport.topToken(memorySystem, STRUCTURES);
        return "memory:structure_atlas:mentions=" + mentions + ":positions=" + positions + ":top=" + top;
    }
}
