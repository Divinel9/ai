package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class DialogueEventLoggerTest {
    @Test
    void testEventLogging() {
        DialogueEventLogger logger = new DialogueEventLogger();
        logger.logEvent(DialogueEventLogger.LOG_EVENT_GREETING, "", 1L);
        assertEquals(1, logger.generateStats().greetingCount());
    }

    @Test
    void testStatsGeneration() {
        DialogueEventLogger logger = new DialogueEventLogger();
        logger.logEvent(DialogueEventLogger.LOG_EVENT_CHAT, "", 1L);
        logger.logEvent(DialogueEventLogger.LOG_EVENT_COMMAND, "", 2L);
        assertEquals(2, logger.generateStats().totalEvents());
    }
}
