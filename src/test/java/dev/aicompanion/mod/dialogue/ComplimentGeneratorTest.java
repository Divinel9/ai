package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class ComplimentGeneratorTest {
    @Test
    void generatesContextualCompliment() {
        ComplimentGenerator generator = new ComplimentGenerator();
        assertEquals("dialogue:compliment:combat", generator.generate("combat").lineCode());
    }
}
