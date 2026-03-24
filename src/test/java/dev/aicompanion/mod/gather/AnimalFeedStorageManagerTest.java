package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class AnimalFeedStorageManagerTest {
    @Test
    void testEstimateDaysOfFeed() {
        AnimalFeedStorageManager manager = new AnimalFeedStorageManager();
        manager.setFeedStock("wheat", 24);

        assertEquals(3, manager.estimateDaysOfFeed("wheat", 4));
    }
}
