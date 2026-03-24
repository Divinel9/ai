package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class Round2DialoguePhase3Test {
    @Test
    void punGeneratorIsDeterministic() {
        PunGenerator generator = new PunGenerator();
        assertEquals("dialogue:pun:creeper", generator.generate(1L).message());
    }

    @Test
    void combatAdviceGeneratorPrefersHealWhenLow() {
        CombatAdviceGenerator generator = new CombatAdviceGenerator();
        assertEquals("heal", generator.advise(true, false, false).focus());
    }

    @Test
    void loreKnowledgeBaseReturnsSpecificEntryForEnd() {
        LoreKnowledgeBase base = new LoreKnowledgeBase();
        assertEquals(true, base.lookup("end").specific());
    }
}
