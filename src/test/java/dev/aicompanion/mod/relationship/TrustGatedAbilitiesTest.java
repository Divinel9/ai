package dev.aicompanion.mod.relationship;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class TrustGatedAbilitiesTest {
    @Test
    void testAbilityUnlock() {
        assertTrue(new TrustGatedAbilities().isAbilityUnlocked("ability.auto_heal", 60.0D));
    }

    @Test
    void testUnlockedAbilitiesList() {
        assertEquals(2, new TrustGatedAbilities().getUnlockedAbilities(60.0D).size());
    }
}
