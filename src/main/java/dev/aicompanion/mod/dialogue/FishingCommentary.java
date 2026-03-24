package dev.aicompanion.mod.dialogue;

public final class FishingCommentary {
    public FishingLine comment(String catchType, long bobberWaitTicks, boolean raining, double treasureChance) {
        String focus = treasureChance > 0.2D ? "treasure" : raining ? "lucky_weather" : bobberWaitTicks > 80L ? "patience" : "bite";
        String message = "dialogue:fishing:catch=" + sanitize(catchType) + ":focus=" + focus;
        return new FishingLine(message, focus, treasureChance);
    }

    private String sanitize(String value) {
        return value == null || value.isBlank() ? "none" : value.trim().toLowerCase();
    }

    public record FishingLine(String message, String focus, double treasureChance) {
    }
}
