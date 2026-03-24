package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class AnimalSeasonalBreedingTest {
    @Test
    void testIsBreedingSeason() {
        AnimalSeasonalBreeding breeding = new AnimalSeasonalBreeding();

        assertTrue(breeding.isBreedingSeason("cow", 0L));
        assertFalse(breeding.isBreedingSeason("bee", AnimalSeasonalBreeding.ANIMAL_SEASON_TICKS * 3L));
    }
}
