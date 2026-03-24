package dev.aicompanion.mod.voice;

public final class VoiceInterruptDetector {
    static final long INTERRUPT_GRACE_PERIOD_MS = 500L;
    static final long INTERRUPT_FADE_MS = 100L;

    private long lastInterruptAtMs;

    public boolean detectInterrupt(boolean companionSpeaking, boolean playerSpeaking) {
        long now = System.currentTimeMillis();
        if (!companionSpeaking || !playerSpeaking) {
            return false;
        }
        if (now - this.lastInterruptAtMs < INTERRUPT_GRACE_PERIOD_MS) {
            return false;
        }
        this.lastInterruptAtMs = now;
        return true;
    }

    public boolean handleInterrupt(StreamingSpeechHandle currentSpeech) {
        if (currentSpeech == null) {
            return false;
        }
        currentSpeech.cancel();
        return true;
    }

    public long getLastInterruptAtMs() {
        return this.lastInterruptAtMs;
    }
}
