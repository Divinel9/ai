package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class SentenceTypeDetectorTest {
    @Test
    void detectsInterrogativeSentence() {
        assertEquals(SentenceType.INTERROGATIVE, SentenceTypeDetector.detect("지금 어디야?"));
    }

    @Test
    void detectsImperativeSentence() {
        assertEquals(SentenceType.IMPERATIVE, SentenceTypeDetector.detect("나무 캐줘"));
    }

    @Test
    void detectsDeclarativeSentence() {
        assertEquals(SentenceType.DECLARATIVE, SentenceTypeDetector.detect("알겠어"));
    }
}
