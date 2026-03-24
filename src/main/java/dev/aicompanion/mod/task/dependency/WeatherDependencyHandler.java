package dev.aicompanion.mod.task.dependency;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import java.util.Locale;
import net.minecraft.server.world.ServerWorld;

public final class WeatherDependencyHandler {
    public static final int WEATHER_CHECK_INTERVAL_TICKS = 100;
    private static final String WEATHER_CONDITION_KEY = "weather_condition";
    private static final String ANY_WEATHER = "any";
    private static final String CLEAR_WEATHER = "clear";
    private static final String RAIN_WEATHER = "rain";
    private static final String THUNDER_WEATHER = "thunder";

    public boolean isWeatherSuitable(CompanionTask task, ServerWorld world) {
        if (task == null) {
            return false;
        }
        String requiredWeather = resolveRequiredWeather(task);
        if (ANY_WEATHER.equals(requiredWeather)) {
            return true;
        }
        if (world == null) {
            return false;
        }
        return switch (requiredWeather) {
            case CLEAR_WEATHER -> !world.isRaining() && !world.isThundering();
            case RAIN_WEATHER -> world.isRaining() && !world.isThundering();
            case THUNDER_WEATHER -> world.isThundering();
            default -> true;
        };
    }

    private static String resolveRequiredWeather(CompanionTask task) {
        String explicit = readCondition(task.params());
        if (!explicit.equals(ANY_WEATHER)) {
            return explicit;
        }
        String actionId = task.actionId().toLowerCase(Locale.ROOT);
        if (actionId.contains("build") || actionId.contains("repair") || actionId.contains("clear")) {
            return CLEAR_WEATHER;
        }
        if (actionId.contains("fish")) {
            return RAIN_WEATHER;
        }
        return ANY_WEATHER;
    }

    private static String readCondition(JsonObject params) {
        if (params == null || !params.has(WEATHER_CONDITION_KEY)) {
            return ANY_WEATHER;
        }
        String normalized = params.get(WEATHER_CONDITION_KEY).getAsString().trim().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case CLEAR_WEATHER, RAIN_WEATHER, THUNDER_WEATHER -> normalized;
            default -> ANY_WEATHER;
        };
    }
}
