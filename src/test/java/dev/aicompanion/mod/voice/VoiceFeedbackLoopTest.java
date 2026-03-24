package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class VoiceFeedbackLoopTest {
    @Test
    void mutesMicWhenFeedbackDetected() {
        VoiceFeedbackLoop loop = new VoiceFeedbackLoop();
        byte[] audio = new byte[] {1, 2, 3, 4};
        VoiceFeedbackLoop.FeedbackResult result = loop.analyze(audio, audio, true);
        assertTrue(result.shouldMuteMic());
    }
}
