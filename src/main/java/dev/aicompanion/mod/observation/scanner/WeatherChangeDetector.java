package dev.aicompanion.mod.observation.scanner;

import java.util.Locale;
import java.util.Optional;
import net.minecraft.server.world.ServerWorld;

public final class WeatherChangeDetector {
    public String getWeatherState(ServerWorld world) {
        if (world == null) {
            return "clear";
        }
        if (world.isThundering()) {
            return "thunder";
        }
        if (world.isRaining()) {
            return "rain";
        }
        return "clear";
    }

    public Optional<String> detectChange(String prevWeather, String currentWeather) {
        String previous = normalize(prevWeather);
        String current = normalize(currentWeather);
        if (previous.equals(current)) {
            return Optional.empty();
        }
        return Optional.of("observation:weather_change:from=" + previous + ":to=" + current);
    }

    private String normalize(String weather) {
        return weather == null || weather.isBlank() ? "clear" : weather.toLowerCase(Locale.ROOT);
    }
}
