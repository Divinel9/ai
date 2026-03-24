package dev.aicompanion.mod.dialogue;

public final class PhilosophicalMusing {
    public MusingLine reflect(String topic, boolean dangerNearby, boolean atNight) {
        String focus = dangerNearby ? "survival" : atNight ? "stars" : "meaning";
        String message = "dialogue:musing:topic=" + sanitize(topic) + ":focus=" + focus;
        return new MusingLine(message, focus);
    }

    private String sanitize(String value) {
        return value == null || value.isBlank() ? "world" : value.trim().toLowerCase();
    }

    public record MusingLine(String message, String focus) {
    }
}
