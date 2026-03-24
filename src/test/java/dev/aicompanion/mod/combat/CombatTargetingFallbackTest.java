package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CombatTargetingFallbackTest {
    @Test
    void resolvesKnownAnimalTargetsThroughRegistryLexicon() {
        assertEquals("pig", CombatTargeting.normalizeRequestedTarget("pig"));
        assertEquals("cow", CombatTargeting.normalizeRequestedTarget("소"));
    }

    @Test
    void fallsBackUnknownTargetsToHostile() {
        assertEquals("hostile", CombatTargeting.normalizeRequestedTarget("weird unknown monster"));
        assertEquals("hostile", CombatTargeting.normalizeRequestedTarget("???"));
    }

    @Test
    void preservesBlankRequests() {
        assertTrue(CombatTargeting.normalizeRequestedTarget("").isBlank());
        assertTrue(CombatTargeting.normalizeRequestedTarget("   ").isBlank());
    }
}
