package dev.aicompanion.mod.dialogue;

public final class SeasonalDialogue {
    public SeasonLine comment(String season, boolean holidayMood, boolean farmingBusy) {
        String focus = holidayMood ? "festive" : farmingBusy ? "harvest" : "seasonal";
        String message = "dialogue:seasonal:season=" + sanitize(season) + ":focus=" + focus;
        return new SeasonLine(message, focus);
    }

    private String sanitize(String value) {
        return value == null || value.isBlank() ? "default" : value.trim().toLowerCase();
    }

    public record SeasonLine(String message, String focus) {
    }
}
