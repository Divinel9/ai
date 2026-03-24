package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class NegationParserTest {
    @Test void testNegation() {
        assertTrue(new NegationParser().parseNegation("캐지 마"));
    }

    @Test void testFullStop() {
        assertTrue(new NegationParser().parseFullStop("그만해"));
    }
}
