package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class AnimalTaskControllerBreedingTest {
    @Test
    void detectsOvercrowdingAtThreshold() {
        assertTrue(AnimalTaskController.isOvercrowded(20));
        assertTrue(AnimalTaskController.isOvercrowded(25));
        assertFalse(AnimalTaskController.isOvercrowded(19));
    }

    @Test
    void overcrowdingMessageIncludesCount() {
        String msg = AnimalTaskController.overcrowdingMessage("cow", 25);
        assertEquals("animal:overcrowded:cow:25", msg);
    }
}
