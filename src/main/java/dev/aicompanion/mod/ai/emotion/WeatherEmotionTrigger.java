package dev.aicompanion.mod.ai.emotion;

public final class WeatherEmotionTrigger {
    static final double RAIN_SAD_PROBABILITY = 0.3D;
    static final double CLEAR_HAPPY_PROBABILITY = 0.2D;
    static final double THUNDER_AFRAID_PROBABILITY = 0.5D;

    public EmotionState onWeatherChange(String weather) {
        String normalized = weather == null ? "" : weather.trim().toLowerCase();
        return switch (normalized) {
            case "rain" -> EmotionState.SAD;
            case "clear" -> EmotionState.HAPPY;
            case "thunder", "storm" -> EmotionState.AFRAID;
            default -> EmotionState.CALM;
        };
    }
}
