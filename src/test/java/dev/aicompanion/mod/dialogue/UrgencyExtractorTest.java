package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class UrgencyExtractorTest {
    @Test
    void extractsHighUrgencyFromFastCommand() {
        assertEquals(UrgencyLevel.HIGH, UrgencyExtractor.extract("빨리 캐줘"));
    }

    @Test
    void extractsLowUrgencyFromSlowCommand() {
        assertEquals(UrgencyLevel.LOW, UrgencyExtractor.extract("천천히 가줘"));
    }

    @Test
    void defaultsToNormalUrgencyForNeutralCommand() {
        assertEquals(UrgencyLevel.NORMAL, UrgencyExtractor.extract("나무 캐줘"));
    }

    @Test
    void testUrgencyInference() {
        assertEquals(UrgencyExtractor.URGENCY_CRITICAL, UrgencyExtractor.inferUrgency("지금 당장 와"));
        assertEquals(UrgencyExtractor.URGENCY_LOW, UrgencyExtractor.inferUrgency("나중에 해"));
    }

    @Test
    void testExecutionPriority() {
        assertEquals(UrgencyExtractor.PRIORITY_IMMEDIATE, UrgencyExtractor.getExecutionPriority(UrgencyExtractor.URGENCY_CRITICAL));
        assertEquals(UrgencyExtractor.PRIORITY_LOW, UrgencyExtractor.getExecutionPriority(UrgencyExtractor.URGENCY_LOW));
    }
}
