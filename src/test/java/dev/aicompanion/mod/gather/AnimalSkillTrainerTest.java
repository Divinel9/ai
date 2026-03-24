package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class AnimalSkillTrainerTest {
    @Test
    void testTrainAnimal() {
        AnimalSkillTrainer trainer = new AnimalSkillTrainer();

        assertEquals(30, trainer.trainAnimal("wolf:1", "guard", 3));
        assertEquals(100, trainer.trainAnimal("wolf:1", "guard", 10));
        assertTrue(trainer.isMastered("wolf:1", "guard"));
    }
}
