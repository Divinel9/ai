package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class UrgencyParserTest {
    @Test void testHighUrgency() {
        assertEquals(UrgencyParser.Priority.HIGH, new UrgencyParser().parseUrgency("빨리!"));
    }

    @Test void testSlowDown() {
        assertEquals(0.7D, new UrgencyParser().parseSlowDown("천천히"), 1.0E-6D);
    }
}
