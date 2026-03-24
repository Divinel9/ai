package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class AnimalBreedingPairOptimizerTest {
    @Test
    void testFindOptimalPairs() {
        AnimalBreedingPairOptimizer optimizer = new AnimalBreedingPairOptimizer();

        List<AnimalBreedingPairOptimizer.AnimalPair> pairs = optimizer.findOptimalPairs(
            List.of("cow_1", "sheep_1", "cow_2", "cow_3"),
            "cow"
        );

        assertEquals(1, pairs.size());
        assertEquals("cow_1", pairs.get(0).first());
        assertEquals("cow_2", pairs.get(0).second());
    }
}
