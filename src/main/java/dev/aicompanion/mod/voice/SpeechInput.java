package dev.aicompanion.mod.voice;

public record SpeechInput(
    String transcript,
    String locale,
    double confidence
) {
    public String normalizedTranscript() {
        return this.transcript == null ? "" : this.transcript.trim();
    }

    public boolean hasTranscript() {
        return !normalizedTranscript().isBlank();
    }
}
