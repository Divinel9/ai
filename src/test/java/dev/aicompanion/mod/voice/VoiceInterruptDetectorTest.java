package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class VoiceInterruptDetectorTest {
    @Test
    void testInterruptDetection() {
        VoiceInterruptDetector detector = new VoiceInterruptDetector();
        assertTrue(detector.detectInterrupt(true, true));
        assertFalse(detector.detectInterrupt(true, true));
    }

    @Test
    void testTtsInterruption() {
        TestHandle handle = new TestHandle();
        assertTrue(new VoiceInterruptDetector().handleInterrupt(handle));
        assertTrue(handle.cancelled);
    }

    private static final class TestHandle implements StreamingSpeechHandle {
        private boolean cancelled;

        @Override
        public boolean isStreaming() {
            return true;
        }

        @Override
        public void cancel() {
            this.cancelled = true;
        }
    }
}
