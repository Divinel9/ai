package dev.aicompanion.mod.observation.resource;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class OreDensityEstimatorTest {
    @Test
    void testIronOreDensity() {
        Map<String, Float> density = OreDensityEstimator.estimateDensityFromCounts(Map.of("iron_ore", 8), 2);
        assertEquals(4.0F, density.getOrDefault("iron_ore", 0.0F));
    }
}
