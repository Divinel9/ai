package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.OptionalLong;
import org.junit.jupiter.api.Test;

final class TimeExpressionParserTest {

    @Test
    void parsesSeconds() {
        OptionalLong result = TimeExpressionParser.parseDurationTicks("10초 동안");
        assertTrue(result.isPresent());
        assertEquals(200L, result.getAsLong()); // 10 * 20 ticks
    }

    @Test
    void parsesMinutes() {
        OptionalLong result = TimeExpressionParser.parseDurationTicks("3분 기다려");
        assertTrue(result.isPresent());
        assertEquals(3600L, result.getAsLong()); // 3 * 1200 ticks
    }

    @Test
    void parsesJamkkan() {
        OptionalLong result = TimeExpressionParser.parseDurationTicks("잠깐 멈춰");
        assertTrue(result.isPresent());
        assertEquals(100L, result.getAsLong());
    }

    @Test
    void parsesGyesok() {
        OptionalLong result = TimeExpressionParser.parseDurationTicks("계속 따라와");
        assertTrue(result.isPresent());
        assertEquals(6000L, result.getAsLong());
    }

    @Test
    void parsesOrae() {
        OptionalLong result = TimeExpressionParser.parseDurationTicks("오래 기다려");
        assertTrue(result.isPresent());
        assertEquals(12000L, result.getAsLong());
    }

    @Test
    void nullReturnsEmpty() {
        assertFalse(TimeExpressionParser.parseDurationTicks(null).isPresent());
    }

    @Test
    void unrecognizedReturnsEmpty() {
        assertFalse(TimeExpressionParser.parseDurationTicks("나무 캐줘").isPresent());
    }
}
