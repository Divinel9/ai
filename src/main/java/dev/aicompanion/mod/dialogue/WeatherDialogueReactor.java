package dev.aicompanion.mod.dialogue;

public final class WeatherDialogueReactor {
    public WeatherReaction react(String weather, boolean stormy, boolean outdoors) {
        String focus = stormy ? "storm" : outdoors ? "fieldwork" : "cozy";
        String message = "dialogue:weather_reactor:weather=" + sanitize(weather) + ":focus=" + focus;
        return new WeatherReaction(message, focus);
    }

    private String sanitize(String value) {
        return value == null || value.isBlank() ? "clear" : value.trim().toLowerCase();
    }

    public record WeatherReaction(String message, String focus) {
    }
}
