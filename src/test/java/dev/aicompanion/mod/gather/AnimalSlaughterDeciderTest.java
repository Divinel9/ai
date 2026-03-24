package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class AnimalSlaughterDeciderTest {
    @Test
    void testShouldSlaughter() {
        AnimalSlaughterDecider decider = new AnimalSlaughterDecider();

        assertTrue(decider.shouldSlaughter("cow", 9, 4));
        assertFalse(decider.shouldSlaughter("cow", 3, 4));
    }
}
