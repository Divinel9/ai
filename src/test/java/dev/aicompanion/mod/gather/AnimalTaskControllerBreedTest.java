package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class AnimalTaskControllerBreedTest {
    @Test
    void detectsBreedablePairWhenAnimalsAndFoodAreReady() {
        assertTrue(AnimalTaskController.canBreedPair(2, 2));
        assertTrue(AnimalTaskController.didConsumeBreedingFood(4, 2, 2));
    }

    @Test
    void reportsFoodShortageClearly() {
        assertFalse(AnimalTaskController.canBreedPair(2, 1));
        assertEquals("animal:breed_food_missing:cow:1", AnimalTaskController.breedingFoodShortageMessage("cow", 1));
    }

    @Test
    void exposesSuccessMessageCooldownAndFailureResetStage() {
        assertEquals("animal:breed:cow:growth=24000:cooldown=6000", AnimalTaskController.breedingSuccessMessage("cow"));
        assertEquals(6000L, AnimalTaskController.breedingCooldownTicks());
        assertEquals("continue", AnimalTaskController.animalFailureStrategyStage(0));
    }

    @Test
    void calculatesMissingBreedingFoodCount() {
        assertEquals(0, AnimalTaskController.missingBreedingFoodCount(2, 2));
        assertEquals(1, AnimalTaskController.missingBreedingFoodCount(1, 2));
        assertEquals(2, AnimalTaskController.missingBreedingFoodCount(0, 2));
    }
}
