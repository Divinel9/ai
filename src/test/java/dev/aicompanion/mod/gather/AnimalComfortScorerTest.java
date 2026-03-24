package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class AnimalComfortScorerTest {
    @Test
    void testCalculateComfort() {
        AnimalComfortScorer scorer = new AnimalComfortScorer();

        assertEquals(100, scorer.calculateComfort(20, 10, true, true));
        assertEquals(26, scorer.calculateComfort(3, 4, false, false));
    }
}
