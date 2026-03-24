package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class AnimalFeedOptimizerTest {
    @Test
    void testOptimizeFeedDistribution() {
        AnimalFeedOptimizer optimizer = new AnimalFeedOptimizer();

        Map<String, Integer> plan = optimizer.optimizeFeedDistribution(Map.of("cow", 20, "sheep", 5), Map.of("cow", 6, "sheep", 4));

        assertEquals(12, plan.get("cow"));
        assertEquals(5, plan.get("sheep"));
        assertEquals("animal:feed_optimize:types=2:total=17:waste_tolerance=0.1", optimizer.emitCode(plan));
    }
}
