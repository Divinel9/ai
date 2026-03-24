package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class AnimalPenDesignRecommenderTest {
    @Test
    void testRecommendDesign() {
        AnimalPenDesignRecommender recommender = new AnimalPenDesignRecommender();

        AnimalPenDesignRecommender.PenDesignRecommendation recommendation = recommender.recommendDesign("chicken", 6);

        assertEquals("chicken", recommendation.animalType());
        assertTrue(recommendation.width() >= 4);
        assertEquals("compact_grid", recommendation.layout());
    }
}
