package dev.aicompanion.mod.memory;

import java.util.Set;

public final class MemoryAnimalPopulation {
    private static final Set<String> ANIMALS = Set.of("cow", "sheep", "pig", "chicken", "horse", "wolf", "cat", "bee");

    public String build(MemorySystem memorySystem) {
        int sightings = MemoryAdvancedReportSupport.countByTokens(memorySystem, ANIMALS.toArray(String[]::new));
        String top = MemoryAdvancedReportSupport.topToken(memorySystem, ANIMALS);
        return "memory:animal_population:sightings=" + sightings + ":top=" + top + ":hotspot=" + MemoryAdvancedReportSupport.busiestBucket(memorySystem, ANIMALS.toArray(String[]::new));
    }
}
