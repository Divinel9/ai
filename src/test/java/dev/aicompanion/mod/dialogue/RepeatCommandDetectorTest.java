package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class RepeatCommandDetectorTest {
    @Test
    void notRepeatedWithFewerThanThree() {
        RepeatCommandDetector detector = new RepeatCommandDetector();
        detector.record("나무 캐줘");
        detector.record("나무 캐줘");
        assertFalse(detector.isRepeated());
    }

    @Test
    void repeatedAfterThreeSame() {
        RepeatCommandDetector detector = new RepeatCommandDetector();
        detector.record("나무 캐줘");
        detector.record("나무 캐줘");
        detector.record("나무 캐줘");
        assertTrue(detector.isRepeated());
    }

    @Test
    void testRepeatQuestionDetection() {
        RepeatCommandDetector detector = new RepeatCommandDetector();
        assertTrue(detector.isRepeatQuestion("이거 뭐야?", List.of("이거 뭐야?")));
    }

    @Test
    void testRepeatResponseEscalation() {
        RepeatCommandDetector detector = new RepeatCommandDetector();
        assertEquals(RepeatCommandDetector.REPEAT_RESPONSE_FIRST, detector.getRepeatResponseCode(1));
        assertEquals(RepeatCommandDetector.REPEAT_RESPONSE_ANNOYED, detector.getRepeatResponseCode(3));
    }

    @Test
    void testDuplicateExecutionPrevention() {
        assertTrue(new RepeatCommandDetector().isDuplicateExecution("채굴", 10L, 20L));
    }
}
