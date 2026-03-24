package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class AnimalVetCheckTest {
    @Test
    void testPerformVetCheck() {
        AnimalVetCheck vetCheck = new AnimalVetCheck();

        AnimalVetCheck.VetResult result = vetCheck.performVetCheck("cow-2", 18.0F, 1200, true);

        assertEquals("healthy", result.status());
        assertEquals("cow-2", result.animalId());
    }
}
