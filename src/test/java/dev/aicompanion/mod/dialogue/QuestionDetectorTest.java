package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

final class QuestionDetectorTest {

    @Test
    void questionMarkDetected() {
        assertTrue(QuestionDetector.isQuestion("이거 뭐야?"));
    }

    @Test
    void questionEndingDetected() {
        assertTrue(QuestionDetector.isQuestion("어디야"));
    }

    @Test
    void statementNotQuestion() {
        assertFalse(QuestionDetector.isQuestion("나무 캐줘"));
    }

    @Test
    void nullNotQuestion() {
        assertFalse(QuestionDetector.isQuestion(null));
    }

    @Test
    void blankNotQuestion() {
        assertFalse(QuestionDetector.isQuestion(""));
    }

    @Test
    void extractTopicFromPrefixed() {
        Optional<String> topic = QuestionDetector.extractQuestionTopic("뭐 먹을까?");
        assertTrue(topic.isPresent());
        assertEquals("먹을까", topic.get());
    }

    @Test
    void nonQuestionHasNoTopic() {
        Optional<String> topic = QuestionDetector.extractQuestionTopic("나무 캐줘");
        assertFalse(topic.isPresent());
    }
}
