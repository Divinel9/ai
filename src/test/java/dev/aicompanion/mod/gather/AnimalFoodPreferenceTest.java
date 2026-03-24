package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class AnimalFoodPreferenceTest {
    @Test
    void testRecordAndGetPreference() {
        AnimalFoodPreference preference = new AnimalFoodPreference();

        preference.recordPreference("cow", "wheat");

        assertEquals("wheat", preference.getPreferredFood("cow"));
    }
}
