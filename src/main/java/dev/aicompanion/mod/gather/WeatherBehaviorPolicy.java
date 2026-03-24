package dev.aicompanion.mod.gather;

import java.util.Locale;
import java.util.Optional;
import net.minecraft.server.world.ServerWorld;

public final class WeatherBehaviorPolicy {
    static final String SHELTER_TRIGGER_WEATHER = "thunderstorm";
    static final int SHELTER_SEARCH_RADIUS = 20;
    static final String RAIN_FARM_OPPORTUNITY_CODE = "env.rain_farm";
    static final float RAIN_GROWTH_BONUS = 1.5F;
    static final String THUNDER_DANGER_CODE = "env.thunder_danger";
    static final String THUNDER_SAFE_BEHAVIOR = "behavior.seek_shelter";

    private WeatherBehaviorPolicy() {
    }

    public static WeatherType detect(ServerWorld world) {
        if (world == null) {
            return WeatherType.CLEAR;
        }
        if (world.isThundering()) {
            return WeatherType.THUNDER;
        }
        if (world.isRaining()) {
            return WeatherType.RAIN;
        }
        return WeatherType.CLEAR;
    }

    public static String getPolicy(WeatherType weather) {
        return switch (weather == null ? WeatherType.CLEAR : weather) {
            case THUNDER -> "env:weather_policy:seek_shelter";
            case RAIN -> "env:weather_policy:prefer_indoor";
            case CLEAR -> "env:weather_policy:normal";
        };
    }

    public static boolean shouldSeekShelter(WeatherType weather) {
        return weather == WeatherType.THUNDER;
    }

    public static boolean shouldPreferIndoor(WeatherType weather) {
        return weather == WeatherType.RAIN || weather == WeatherType.THUNDER;
    }

    public static boolean shouldBuildEmergencyShelter(String weather, boolean hasNearbyShelter) {
        return isShelterTriggerWeather(weather) && !hasNearbyShelter;
    }

    public static Optional<String> detectRainFarmingOpportunity(String weather, boolean hasNearbyFarm) {
        if (!hasNearbyFarm || !isRainWeather(weather)) {
            return Optional.empty();
        }
        return Optional.of(RAIN_FARM_OPPORTUNITY_CODE + ":bonus=" + RAIN_GROWTH_BONUS);
    }

    public static String handleThunderstorm(boolean isOutdoors, boolean hasHighGround) {
        if (!isOutdoors) {
            return THUNDER_SAFE_BEHAVIOR;
        }
        if (hasHighGround) {
            return THUNDER_DANGER_CODE + ":avoid_high_ground";
        }
        return THUNDER_DANGER_CODE + ":seek_shelter";
    }

    private static boolean isShelterTriggerWeather(String weather) {
        String normalized = normalizeWeather(weather);
        return normalized.contains(SHELTER_TRIGGER_WEATHER) || normalized.contains(WeatherType.THUNDER.name().toLowerCase(Locale.ROOT));
    }

    private static boolean isRainWeather(String weather) {
        return normalizeWeather(weather).contains("rain");
    }

    private static String normalizeWeather(String weather) {
        return weather == null ? "" : weather.toLowerCase(Locale.ROOT).replace(' ', '_');
    }

    public enum WeatherType {
        CLEAR,
        RAIN,
        THUNDER
    }
}
