package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.List;

public final class EnvironmentChangeAlertSystem {
    static final String ALERT_BIOME_CHANGE = "env.biome_change";
    static final String ALERT_WEATHER_CHANGE = "env.weather_change";

    public List<String> detectChange(String previousBiome, String currentBiome, String previousWeather, String currentWeather) {
        List<String> alerts = new ArrayList<>();
        if (previousBiome != null && currentBiome != null && !previousBiome.isBlank() && !previousBiome.equals(currentBiome)) {
            alerts.add(ALERT_BIOME_CHANGE + ":" + previousBiome + "->" + currentBiome);
        }
        if (previousWeather != null && currentWeather != null && !previousWeather.isBlank() && !previousWeather.equals(currentWeather)) {
            alerts.add(ALERT_WEATHER_CHANGE + ":" + previousWeather + "->" + currentWeather);
        }
        return alerts;
    }
}
