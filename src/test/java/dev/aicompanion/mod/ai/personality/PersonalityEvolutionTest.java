package dev.aicompanion.mod.ai.personality;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class PersonalityEvolutionTest {
    @Test void combatEvolvesToBrave() { PersonalityEvolution e = new PersonalityEvolution(); for(int i=0;i<100;i++) e.recordExperience("combat"); assertEquals(PersonalityType.BRAVE, e.evaluateEvolution(PersonalityType.CAUTIOUS).orElseThrow()); }
    @Test void belowThresholdNoEvolution() { PersonalityEvolution e = new PersonalityEvolution(); for(int i=0;i<50;i++) e.recordExperience("combat"); assertTrue(e.evaluateEvolution(PersonalityType.CAUTIOUS).isEmpty()); }
    @Test void alreadyBraveStays() { PersonalityEvolution e = new PersonalityEvolution(); for(int i=0;i<100;i++) e.recordExperience("combat"); assertTrue(e.evaluateEvolution(PersonalityType.BRAVE).isEmpty()); }
    @Test void testCombatBraveGrowth() {
        PersonalityEvolution evolution = new PersonalityEvolution();
        for (int i = 0; i < 10; i++) evolution.recordCombat();
        assertEquals(0.05D, evolution.getTendency(PersonalityType.BRAVE));
    }
    @Test void testExplorationCuriousGrowth() {
        PersonalityEvolution evolution = new PersonalityEvolution();
        for (int i = 0; i < 10; i++) evolution.recordExploration();
        assertEquals(0.05D, evolution.getTendency(PersonalityType.CURIOUS));
    }
    @Test void testCommandLoyalGrowth() {
        PersonalityEvolution evolution = new PersonalityEvolution();
        for (int i = 0; i < 20; i++) evolution.recordCommand();
        assertEquals(0.05D, evolution.getTendency(PersonalityType.LOYAL));
    }
    @Test void buildsEvolutionSnapshot() {
        PersonalityEvolution evolution = new PersonalityEvolution();
        for (int i = 0; i < 10; i++) evolution.recordExploration();
        assertEquals(PersonalityType.CURIOUS, evolution.buildEvolutionSnapshot(PersonalityType.CAUTIOUS).dominant());
    }
}
