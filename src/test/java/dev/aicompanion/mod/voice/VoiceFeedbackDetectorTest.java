package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class VoiceFeedbackDetectorTest {
    @Test
    void testFeedbackDetection() {
        byte[] input = new byte[] {1, 2, 3, 4};
        byte[] output = new byte[] {1, 2, 3, 4};
        assertTrue(VoiceFeedbackDetector.detectFeedback(input, output));
    }

    @Test
    void testAutoMicMute() {
        assertTrue(VoiceFeedbackDetector.shouldMuteMic(true));
        assertFalse(VoiceFeedbackDetector.shouldMuteMic(false));
    }
}
