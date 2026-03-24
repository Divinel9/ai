package dev.aicompanion.mod.ai.personality;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class PersonalityCombatBiasTest {
    @Test void braveBias() { PersonalityCombatBias.CombatBias b = new PersonalityCombatBias().getCombatBias(PersonalityType.BRAVE); assertEquals(1.5D, b.attackWeight()); assertEquals(0.2D, b.retreatThreshold()); }
    @Test void cautiousBias() { PersonalityCombatBias.CombatBias b = new PersonalityCombatBias().getCombatBias(PersonalityType.CAUTIOUS); assertEquals(1.5D, b.defenseWeight()); assertEquals(0.5D, b.retreatThreshold()); }
    @Test void curiousBalanced() { PersonalityCombatBias.CombatBias b = new PersonalityCombatBias().getCombatBias(PersonalityType.CURIOUS); assertEquals(1.0D, b.attackWeight()); assertEquals(1.0D, b.defenseWeight()); assertEquals(0.3D, b.retreatThreshold()); }
    @Test void testBraveCombatEntryDelay() { assertEquals(0, new PersonalityCombatBias().getCombatEntryDelay(PersonalityType.BRAVE)); }
    @Test void testBraveRetreatThreshold() { assertEquals(0.2D, new PersonalityCombatBias().getRetreatThreshold(PersonalityType.BRAVE)); }
    @Test void testCautiousCombatEntryDelay() { assertEquals(60, new PersonalityCombatBias().getCombatEntryDelay(PersonalityType.CAUTIOUS)); }
    @Test void testCautiousRetreatThreshold() { assertEquals(0.5D, new PersonalityCombatBias().getRetreatThreshold(PersonalityType.CAUTIOUS)); }
    @Test void testLoyalCommandDelay() { assertEquals(0.8D, new PersonalityCombatBias().getCommandDelayMultiplier(PersonalityType.LOYAL)); }
    @Test void testLoyalAutoProtect() { assertTrue(new PersonalityCombatBias().shouldAutoProtectPlayer(PersonalityType.LOYAL)); }
}
