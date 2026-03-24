package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class AnimalNamingSystemTest {
    @Test
    void testAssignAndGetName() {
        AnimalNamingSystem naming = new AnimalNamingSystem();

        naming.assignName("cow-1", "Bori");

        assertTrue(naming.getAnimalByName("bori").isPresent());
        assertEquals("cow-1", naming.getAnimalByName("Bori").orElseThrow());
    }
}
