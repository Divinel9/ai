package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class UrgencyLevelDetectorTest {

    @Test
    void highUrgencyDetected() {
        assertEquals(UrgencyLevel.HIGH, UrgencyLevelDetector.detect("빨리 도망쳐"));
    }

    @Test
    void lowUrgencyDetected() {
        assertEquals(UrgencyLevel.LOW, UrgencyLevelDetector.detect("천천히 가줘"));
    }

    @Test
    void normalForPlainText() {
        assertEquals(UrgencyLevel.NORMAL, UrgencyLevelDetector.detect("나무 캐줘"));
    }

    @Test
    void nullIsNormal() {
        assertEquals(UrgencyLevel.NORMAL, UrgencyLevelDetector.detect(null));
    }

    @Test
    void blankIsNormal() {
        assertEquals(UrgencyLevel.NORMAL, UrgencyLevelDetector.detect(""));
    }

    @Test
    void urgentKeywordInMiddle() {
        assertEquals(UrgencyLevel.HIGH, UrgencyLevelDetector.detect("좀 서둘러 캐줘"));
    }

    @Test
    void lowKeywordNaJunge() {
        assertEquals(UrgencyLevel.LOW, UrgencyLevelDetector.detect("나중에 해줘"));
    }
}
