package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

final class TimeExpressionCommandParserTest {
    @Test
    void testTimeCommandParsing() {
        TimeExpressionCommandParser.TimeCommand command = new TimeExpressionCommandParser().parseTimeCommand("밤에 집에 가");
        assertEquals(TimeExpressionCommandParser.TIME_NIGHT_TICKS, command.targetTick());
        assertEquals("time.night", command.timeCode());
    }

    @Test
    void testTimeWaitDecision() {
        assertFalse(new TimeExpressionCommandParser().shouldWaitForTime(13000L, 13100L));
    }
}
