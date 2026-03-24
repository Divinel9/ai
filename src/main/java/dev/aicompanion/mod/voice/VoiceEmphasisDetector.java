package dev.aicompanion.mod.voice;

public final class VoiceEmphasisDetector {
    public Emphasis detect(String text) {
        String value = text == null ? "" : text;
        int strongMarkers = 0;
        strongMarkers += value.contains("!") ? 1 : 0;
        strongMarkers += value.equals(value.toUpperCase()) && value.length() > 3 ? 1 : 0;
        strongMarkers += value.contains("?") ? 1 : 0;
        String level = strongMarkers >= 2 ? "strong" : strongMarkers == 1 ? "medium" : "light";
        return new Emphasis(level, strongMarkers);
    }

    public record Emphasis(String level, int markers) {
    }
}
