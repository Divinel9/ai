package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class ExclamationParserTest {
    @Test void testExclamation() {
        assertEquals("nlu:emotion:share", new ExclamationParser().parseExclamation("와!"));
    }

    @Test
    void testExclamationInference() {
        ExclamationParser parser = new ExclamationParser();
        assertEquals(ExclamationParser.EXCL_FEAR, parser.inferFromExclamation("으악!"));
        assertEquals(ExclamationParser.EXCL_SURPRISE, parser.inferFromExclamation("우와!"));
    }
}
