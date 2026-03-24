package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class VoiceSilenceDetectorTest {
    @Test
    void triggersAfterLongSilentWindow() {
        VoiceSilenceDetector detector = new VoiceSilenceDetector();
        VoiceSilenceDetector.SilenceWindow window = detector.detect(10L, 200L, 0.05D, 0.1D);
        assertTrue(window.shouldTriggerDialogue());
    }
}
