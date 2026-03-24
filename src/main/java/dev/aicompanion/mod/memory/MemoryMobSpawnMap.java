package dev.aicompanion.mod.memory;

import java.util.Set;

public final class MemoryMobSpawnMap {
    private static final Set<String> MOBS = Set.of("zombie", "skeleton", "creeper", "spider", "enderman", "villager", "cow", "sheep", "pig", "slime");

    public String build(MemorySystem memorySystem) {
        int sightings = MemoryAdvancedReportSupport.countByTokens(memorySystem, MOBS.toArray(String[]::new));
        String hotspot = MemoryAdvancedReportSupport.busiestBucket(memorySystem, MOBS.toArray(String[]::new));
        String top = MemoryAdvancedReportSupport.topToken(memorySystem, MOBS);
        return "memory:mob_spawn_map:sightings=" + sightings + ":hotspot=" + hotspot + ":top=" + top;
    }
}
