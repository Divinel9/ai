package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

final class MonologueGeneratorTest {
    @Test void testMonologueVariety() {
        MonologueGenerator generator = new MonologueGenerator();
        assertEquals("dialogue:monologue:1", generator.getIdleMonologue(0));
        assertNotEquals(generator.getIdleMonologue(0), generator.getIdleMonologue(1));
    }
}
