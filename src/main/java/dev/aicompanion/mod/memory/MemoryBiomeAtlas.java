package dev.aicompanion.mod.memory;

import java.util.Set;

public final class MemoryBiomeAtlas {
    private static final Set<String> BIOMES = Set.of("plains", "forest", "desert", "jungle", "taiga", "swamp", "savanna", "ocean", "river", "badlands", "snow", "frozen", "nether", "end");

    public String build(MemorySystem memorySystem) {
        int mentions = MemoryAdvancedReportSupport.countByTokens(memorySystem, BIOMES.toArray(String[]::new));
        int positions = MemoryAdvancedReportSupport.uniquePositions(memorySystem, BIOMES.toArray(String[]::new));
        String top = MemoryAdvancedReportSupport.topToken(memorySystem, BIOMES);
        return "memory:biome_atlas:mentions=" + mentions + ":positions=" + positions + ":top=" + top;
    }
}
