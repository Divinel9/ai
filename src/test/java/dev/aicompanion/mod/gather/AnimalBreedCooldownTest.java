package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class AnimalBreedCooldownTest {
    @Test
    void cooldownExpiredAfter6000Ticks() {
        assertTrue(AnimalTaskController.isBreedCooldownExpired(0L, 6000L));
        assertTrue(AnimalTaskController.isBreedCooldownExpired(0L, 7000L));
    }

    @Test
    void cooldownNotExpiredBefore6000Ticks() {
        assertFalse(AnimalTaskController.isBreedCooldownExpired(0L, 5999L));
        assertFalse(AnimalTaskController.isBreedCooldownExpired(1000L, 6000L));
    }

    @Test
    void remainingTicksCalculated() {
        assertEquals(1000L, AnimalTaskController.computeBreedCooldownRemaining(0L, 5000L));
        assertEquals(0L, AnimalTaskController.computeBreedCooldownRemaining(0L, 6000L));
    }
}
