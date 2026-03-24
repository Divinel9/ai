package dev.aicompanion.mod.voice;

public final class VoiceFeedbackLoop {
    public FeedbackResult analyze(byte[] micInput, byte[] speakerOutput, boolean ttsPlaying) {
        boolean feedbackDetected = VoiceFeedbackDetector.detectFeedback(micInput, speakerOutput);
        boolean shouldMuteMic = feedbackDetected || VoiceFeedbackDetector.shouldMuteMic(ttsPlaying);
        long suppressionMs = feedbackDetected ? VoiceFeedbackDetector.FEEDBACK_SUPPRESS_MS : 0L;
        return new FeedbackResult(feedbackDetected, shouldMuteMic, suppressionMs);
    }

    public record FeedbackResult(boolean feedbackDetected, boolean shouldMuteMic, long suppressionMs) {
    }
}
