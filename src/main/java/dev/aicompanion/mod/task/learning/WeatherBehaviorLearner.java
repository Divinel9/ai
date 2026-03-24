package dev.aicompanion.mod.task.learning;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class WeatherBehaviorLearner {
    public static final int WEATHER_STATES = 4;
    public static final int BEHAVIOR_OPTIONS = 6;
    public static final int WEATHER_PATTERN_WINDOW = 10;
    private final Map<String, Map<String, Integer>> weatherActions = new HashMap<>();

    public void record(String weather, String action) {
        String normalizedWeather = normalize(weather);
        String normalizedAction = normalize(action);
        if (!normalizedWeather.isBlank() && !normalizedAction.isBlank()) {
            this.weatherActions.computeIfAbsent(normalizedWeather, ignored -> new HashMap<>()).merge(normalizedAction, 1, Integer::sum);
        }
    }

    public String getBestAction(String weather) {
        return this.weatherActions.getOrDefault(normalize(weather), Map.of()).entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse("");
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
