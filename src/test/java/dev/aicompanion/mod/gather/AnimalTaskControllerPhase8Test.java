package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class AnimalTaskControllerPhase8Test {

    @Test
    void didFeedAnimal_nullAnimal_returnsFalse() {
        assertFalse(AnimalTaskController.didFeedAnimal(null));
    }

    @Test
    void didBreedAnimals_bothNull_returnsFalse() {
        assertFalse(AnimalTaskController.didBreedAnimals(null, null));
    }

    @Test
    void didShearSheep_null_returnsFalse() {
        assertFalse(AnimalTaskController.didShearSheep(null));
    }

    @Test
    void didMilkCow_noIncrease_returnsFalse() {
        assertFalse(AnimalTaskController.didMilkCow(3, 3));
        assertFalse(AnimalTaskController.didMilkCow(5, 4));
    }

    @Test
    void didMilkCow_withIncrease_returnsTrue() {
        assertTrue(AnimalTaskController.didMilkCow(0, 1));
        assertTrue(AnimalTaskController.didMilkCow(3, 4));
    }
}
