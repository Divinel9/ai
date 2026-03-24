package dev.aicompanion.mod.task.learning;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class EnvironmentalLearningTracker {
    public static final int ENVIRONMENT_COMBINATIONS = 100;
    public static final int MAP_MAX_SIZE = 500;
    public static final int UPDATE_INTERVAL_TICKS = 200;
    public static final int ENV_LEARNING_MIN_SAMPLES = 3;
    public static final int BIOME_BEHAVIOR_MAP_SIZE = 15;
    private final Map<String, int[]> outcomes = new LinkedHashMap<>();
    private final BiomeStrategyLearner biomeStrategyLearner = new BiomeStrategyLearner();
    private final WeatherBehaviorLearner weatherBehaviorLearner = new WeatherBehaviorLearner();

    public void recordEnvironmentOutcome(String biome, String taskType, boolean success) {
        recordEnvironmentOutcome(biome, "", "", taskType, success);
    }

    public void recordEnvironmentOutcome(String biome, String weather, String time, String taskType, boolean success) {
        String key = key(biome, weather, time, taskType);
        if (key.isBlank()) {
            return;
        }
        int[] counts = this.outcomes.computeIfAbsent(key, ignored -> new int[2]);
        counts[success ? 0 : 1]++;
        trim();
        this.biomeStrategyLearner.record(biome, taskType, time, success);
        this.weatherBehaviorLearner.record(weather, taskType);
    }

    public float getSuccessRate(String biome, String taskType) {
        return (float) getSuccessRateValue(biome, taskType);
    }

    public double getSuccessRateValue(String biome, String taskType) {
        String normalizedBiome = normalize(biome);
        String normalizedTask = normalize(taskType);
        if (normalizedBiome.isBlank() || normalizedTask.isBlank()) {
            return 0.0D;
        }
        int successCount = 0;
        int failureCount = 0;
        for (Map.Entry<String, int[]> entry : this.outcomes.entrySet()) {
            String key = entry.getKey();
            if (key.startsWith(normalizedBiome + ":") && key.endsWith(":" + normalizedTask)) {
                successCount += entry.getValue()[0];
                failureCount += entry.getValue()[1];
            }
        }
        int total = successCount + failureCount;
        if (total < ENV_LEARNING_MIN_SAMPLES) {
            return 0.0D;
        }
        return successCount / (double) total;
    }

    public String recommendTask(String biome, String weather, String time) {
        String biomeAction = this.biomeStrategyLearner.getStrategy(biome).action();
        String weatherAction = this.weatherBehaviorLearner.getBestAction(weather);
        if (!biomeAction.isBlank() && biomeAction.equals(weatherAction)) {
            return biomeAction;
        }
        if (!weatherAction.isBlank()) {
            return weatherAction;
        }
        if (!biomeAction.isBlank()) {
            return biomeAction;
        }
        return defaultBehavior(normalize(biome), normalize(weather), normalize(time));
    }

    public double actionBias(String biome, String weather, String time, String taskType) {
        String normalizedTask = normalize(taskType);
        if (normalizedTask.isBlank()) {
            return 0.0D;
        }
        String recommended = recommendTask(biome, weather, time);
        if (recommended.isBlank()) {
            return 0.0D;
        }
        if (recommended.equals(normalizedTask)
            || normalizedTask.startsWith(recommended)
            || recommended.startsWith(normalizedTask)) {
            return 0.25D;
        }
        return -0.1D;
    }

    public String statusCode(String biome, String weather, String time) {
        return "learning:environment:biome="
            + normalize(biome)
            + ":weather="
            + normalize(weather)
            + ":time="
            + normalize(time)
            + ":recommend="
            + recommendTask(biome, weather, time);
    }

    private void trim() {
        if (this.outcomes.size() <= MAP_MAX_SIZE) {
            return;
        }
        String firstKey = this.outcomes.keySet().iterator().next();
        this.outcomes.remove(firstKey);
    }

    private static String defaultBehavior(String biome, String weather, String time) {
        if (biome.contains("desert")) {
            return "gather_water";
        }
        if (biome.contains("jungle")) {
            return "move_careful";
        }
        if (biome.contains("snow") || biome.contains("frozen") || biome.contains("ice")) {
            return "warmup";
        }
        if (biome.contains("nether")) {
            return "fire_resist";
        }
        if (biome.contains("end")) {
            return "look_down";
        }
        if (weather.contains("thunder")) {
            return "return_home";
        }
        if (weather.contains("rain")) {
            return "shelter";
        }
        if (time.contains("night")) {
            return "return_home";
        }
        return "";
    }

    private static String key(String biome, String weather, String time, String taskType) {
        String normalizedBiome = normalize(biome);
        String normalizedWeather = normalize(weather);
        String normalizedTime = normalize(time);
        String normalizedTask = normalize(taskType);
        if (normalizedBiome.isBlank() || normalizedTask.isBlank()) {
            return "";
        }
        return normalizedBiome + ":" + normalizedWeather + ":" + normalizedTime + ":" + normalizedTask;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
