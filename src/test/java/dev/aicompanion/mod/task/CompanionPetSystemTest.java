package dev.aicompanion.mod.task;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class CompanionPetSystemTest {
    @Test
    void buildsStablePetNames() {
        assertEquals("pet_wolf_1", CompanionPetSystem.buildPetName("wolf", 1));
        assertEquals("pet_cat_2", CompanionPetSystem.buildPetName("Cat", 2));
        assertEquals("pet_pet_1", CompanionPetSystem.buildPetName("", 0));
    }
}
