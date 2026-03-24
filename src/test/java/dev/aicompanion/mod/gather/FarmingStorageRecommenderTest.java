package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class FarmingStorageRecommenderTest {
    @Test
    void testRecommendStorage() {
        FarmingStorageRecommender recommender = new FarmingStorageRecommender();

        assertEquals("trade", recommender.recommendStorage("wheat", 140));
        assertEquals("compost", recommender.recommendStorage("beetroot", 8));
        assertEquals("seed_bank", recommender.recommendStorage("wheat_seeds", 24));
        assertEquals("farm:storage:crop=wheat:mode=trade", recommender.emitCode("wheat", "trade"));
    }
}
