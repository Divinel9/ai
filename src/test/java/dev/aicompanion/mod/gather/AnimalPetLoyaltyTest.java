package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class AnimalPetLoyaltyTest {
    @Test
    void testTrackLoyalty() {
        AnimalPetLoyalty loyalty = new AnimalPetLoyalty();

        assertEquals(35, loyalty.trackLoyalty("wolf:pet", "wolf", 3));
        assertEquals("warming", loyalty.getLoyaltyLevel("wolf:pet"));
        assertEquals(100, loyalty.trackLoyalty("wolf:pet", "wolf", 10));
        assertEquals("devoted", loyalty.getLoyaltyLevel("wolf:pet"));
    }
}
