package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class PraiseDetectorTest {
    @Test void detectsPraise() { assertTrue(PraiseDetector.isPraise("잘했어")); }
    @Test void ignoresTaskRequest() { assertFalse(PraiseDetector.isPraise("철광석 캐줘")); }
    @Test void detectsAnotherPraise() { assertTrue(PraiseDetector.isPraise("정말 대단해")); }
}
