package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class Round2DialoguePhase2Test {
    @Test
    void rareFindCommentarySuggestsSecuringLootInDanger() {
        RareFindCommentary commentary = new RareFindCommentary();
        assertEquals("secure", commentary.comment("diamond", true, true).focus());
    }

    @Test
    void randomThoughtGeneratorEmitsDeterministicThought() {
        RandomThoughtGenerator generator = new RandomThoughtGenerator();
        assertEquals("thought:weather", generator.generate(1L).message());
    }

    @Test
    void secretRevealSystemRequiresTrust() {
        SecretRevealSystem system = new SecretRevealSystem();
        assertTrue(system.reveal(95, true, true).revealed());
    }
}
