package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class CombatNarrationGeneratorTest {
    @Test
    void testNarrationGeneration() {
        assertEquals("narration.dodge:zombie", new CombatNarrationGenerator().generateNarration("dodge", "zombie"));
    }
}
