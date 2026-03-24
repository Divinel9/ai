package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class FarmingLayoutOptimizerTest {
    @Test
    void testGenerateOptimalLayout() {
        FarmingLayoutOptimizer optimizer = new FarmingLayoutOptimizer();
        FarmingLayoutOptimizer.FieldLayout layout = optimizer.generateOptimalLayout(18, 18);

        assertEquals(18, layout.width());
        assertEquals(18, layout.depth());
        assertEquals(4, layout.waterSpots().size());
    }
}
