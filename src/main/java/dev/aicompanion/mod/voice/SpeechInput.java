package dev.aicompanion.mod.voice;

public record SpeechInput(
    String transcript,
    String locale,
    double confidence
) {
}
