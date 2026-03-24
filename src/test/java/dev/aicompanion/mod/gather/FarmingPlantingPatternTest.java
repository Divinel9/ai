package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class FarmingPlantingPatternTest {
    @Test
    void testOptimizePlantingPattern() {
        FarmingPlantingPattern pattern = new FarmingPlantingPattern();

        List<List<String>> optimized = pattern.optimizePlantingPattern(3, 3, List.of("wheat", "carrot"));

        assertEquals(3, optimized.size());
        assertEquals(List.of("wheat", "carrot", "wheat"), optimized.get(0));
    }
}
