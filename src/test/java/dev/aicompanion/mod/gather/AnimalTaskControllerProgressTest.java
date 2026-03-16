package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class AnimalTaskControllerProgressTest {
    @Test
    void verifiesMilkResultFromInventoryDelta() {
        assertTrue(AnimalTaskController.didMilkCow(0, 1));
        assertTrue(AnimalTaskController.didMilkCow(2, 3));
        assertFalse(AnimalTaskController.didMilkCow(1, 1));
        assertFalse(AnimalTaskController.didMilkCow(2, 1));
    }
}
