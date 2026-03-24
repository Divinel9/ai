package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class QuestionParserTest {
    @Test void testStatusQuestion() {
        assertTrue(new QuestionParser().parseStatusQuestion("뭐 하고 있어?"));
    }

    @Test void testStatQuestion() {
        assertTrue(new QuestionParser().parseStatQuestion("체력 얼마야?"));
    }

    @Test void testInventoryQuestion() {
        assertTrue(new QuestionParser().parseInventoryQuestion("인벤토리 뭐 있어?"));
    }
}
