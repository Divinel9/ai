package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CriticismDetectorTest {
    @Test void detectsCriticism() { assertTrue(CriticismDetector.isCriticism("왜 그렇게 못해")); }
    @Test void detectsWhyDidYouDoThatCriticism() { assertTrue(CriticismDetector.isCriticism("왜 그렇게 했어")); }
    @Test void ignoresTaskRequest() { assertFalse(CriticismDetector.isCriticism("철광석 캐줘")); }
    @Test void detectsDisappointment() { assertTrue(CriticismDetector.isCriticism("실망이야")); }
}
