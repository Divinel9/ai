package dev.aicompanion.mod.voice;

public final class VoicePauseInserter {
    public PausePlan insert(String text, boolean suspense, boolean longExplanation) {
        int pauseMs = suspense ? 700 : longExplanation ? 450 : 250;
        String formatted = (text == null ? "" : text.trim()) + "|voice:pause_ms=" + pauseMs;
        return new PausePlan(formatted, pauseMs);
    }

    public record PausePlan(String text, int pauseMs) {
    }
}
