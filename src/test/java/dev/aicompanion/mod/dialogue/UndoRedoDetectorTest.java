package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class UndoRedoDetectorTest {
    @Test
    void testUndoRedoDetection() {
        UndoRedoDetector detector = new UndoRedoDetector();
        assertEquals(UndoRedoDetector.UNDO_INTENT_CODE, detector.detectUndoRedo("방금 거 취소해"));
        assertEquals(UndoRedoDetector.REDO_INTENT_CODE, detector.detectUndoRedo("다시 해"));
    }
}
