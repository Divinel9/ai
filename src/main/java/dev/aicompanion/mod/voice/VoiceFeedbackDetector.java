package dev.aicompanion.mod.voice;

import java.util.Locale;

public final class VoiceFeedbackDetector {
    private static final String[] POSITIVE_KEYWORDS = {
        "고마워", "잘했어", "좋아", "훌륭해", "최고", "멋져", "잘한다", "고맙다", "감사"
    };
    private static final String[] NEGATIVE_KEYWORDS = {
        "못하네", "왜 그래", "싫어", "별로", "나빠", "이상해", "못해", "짜증", "그만"
    };

    private VoiceFeedbackDetector() {
    }

    public static Sentiment detectSentiment(String text) {
        String normalized = text == null ? "" : text.toLowerCase(Locale.ROOT);
        if (normalized.isBlank()) return Sentiment.NEUTRAL;
        for (String keyword : POSITIVE_KEYWORDS) {
            if (normalized.contains(keyword)) return Sentiment.POSITIVE;
        }
        for (String keyword : NEGATIVE_KEYWORDS) {
            if (normalized.contains(keyword)) return Sentiment.NEGATIVE;
        }
        return Sentiment.NEUTRAL;
    }

    public enum Sentiment {
        POSITIVE, NEGATIVE, NEUTRAL
    }

    static final double FEEDBACK_CORRELATION_THRESHOLD = 0.7D;
    static final long FEEDBACK_SUPPRESS_MS = 200L;
    static final long MIC_MUTE_DELAY_MS = 50L;
    static final long MIC_UNMUTE_DELAY_MS = 300L;

    public static boolean detectFeedback(byte[] audioInput, byte[] currentOutput) {
        if (audioInput == null || currentOutput == null || audioInput.length == 0 || currentOutput.length == 0) {
            return false;
        }
        int limit = Math.min(audioInput.length, currentOutput.length);
        double dot = 0.0D;
        double inputPower = 0.0D;
        double outputPower = 0.0D;
        for (int i = 0; i < limit; i++) {
            double input = audioInput[i];
            double output = currentOutput[i];
            dot += input * output;
            inputPower += input * input;
            outputPower += output * output;
        }
        if (inputPower == 0.0D || outputPower == 0.0D) {
            return false;
        }
        double correlation = dot / Math.sqrt(inputPower * outputPower);
        return correlation >= FEEDBACK_CORRELATION_THRESHOLD;
    }

    public static boolean shouldMuteMic(boolean isTtsPlaying) {
        return isTtsPlaying;
    }
}
