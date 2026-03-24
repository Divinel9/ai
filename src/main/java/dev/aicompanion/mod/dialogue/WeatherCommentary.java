package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.personality.SocialStyle;

public final class WeatherCommentary {
    private final SituationalDialogue situationalDialogue = new SituationalDialogue();

    public WeatherLine comment(String weather, boolean severe, boolean shelterRecommended, SocialStyle style) {
        String resolvedWeather = weather == null || weather.isBlank() ? "clear" : weather.trim().toLowerCase();
        String message = this.situationalDialogue.getWeatherDialogue(resolvedWeather, resolvedWeather.hashCode());
        String mood = severe ? "storm_watch" : shelterRecommended ? "shelter" : "clear_move";
        return new WeatherLine(applyStyle(message, style), mood, severe || shelterRecommended);
    }

    private String applyStyle(String message, SocialStyle style) {
        return switch (style == null ? SocialStyle.ADAPTIVE : style) {
            case PLAYFUL -> message + "|tempo=light";
            case FAITHFUL -> message + "|tempo=steady";
            case QUIET -> message + "|tempo=brief";
            case FREEBIRD -> message + "|tempo=free";
            case ADAPTIVE -> message + "|tempo=adaptive";
        };
    }

    public record WeatherLine(String message, String mood, boolean caution) {
    }
}
