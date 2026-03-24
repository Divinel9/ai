package dev.aicompanion.mod.voice;

public final class VoiceSilenceDetector {
    private static final long DEFAULT_TRIGGER_TICKS = 160L;

    public SilenceWindow detect(long lastSpeechTick, long currentTick, double ambientNoise, double threshold) {
        long duration = Math.max(0L, currentTick - Math.max(0L, lastSpeechTick));
        double resolvedThreshold = Math.max(0.0D, threshold);
        boolean silent = ambientNoise <= resolvedThreshold;
        boolean shouldTrigger = silent && duration >= DEFAULT_TRIGGER_TICKS;
        return new SilenceWindow(silent, duration, shouldTrigger);
    }

    public record SilenceWindow(boolean silent, long durationTicks, boolean shouldTriggerDialogue) {
    }
}
