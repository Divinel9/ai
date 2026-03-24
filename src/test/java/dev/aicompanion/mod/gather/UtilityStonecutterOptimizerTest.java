package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class UtilityStonecutterOptimizerTest {
    @Test
    void testOptimizeRecipe() {
        UtilityStonecutterOptimizer optimizer = new UtilityStonecutterOptimizer();

        assertEquals("utility:stonecutter:input=stone:output=stone_bricks:recipes=50", optimizer.optimizeRecipe("stone", "stone_bricks"));
    }
}
