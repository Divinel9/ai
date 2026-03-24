package dev.aicompanion.mod.gather.environment;

import dev.aicompanion.mod.gather.altitude.AltitudeBehaviorAdapter;
import dev.aicompanion.mod.gather.biome.BiomeBehaviorAdapter;
import dev.aicompanion.mod.gather.time.TimeBehaviorAdapter;
import dev.aicompanion.mod.gather.weather.WeatherBehaviorAdapter;

public final class EnvironmentAdaptationEngine {
    private EnvironmentAdaptationEngine() {
    }

    public static String adapt(String biome, String weather, long dayTick, int altitude, int lightLevel) {
        String biomePolicy = BiomeBehaviorAdapter.adaptToBiome(biome);
        String weatherPolicy = WeatherBehaviorAdapter.adaptToWeather(weather, true);
        String timePolicy = TimeBehaviorAdapter.adaptToTime(dayTick, true, 0);
        String altitudePolicy = AltitudeBehaviorAdapter.adaptToAltitude(altitude);
        String cavePolicy = altitude < 40 ? CaveBehavior.adaptToCave(lightLevel, 40) : "env:cave:mode=skip";
        String mode = altitude < 0 || "nether".equalsIgnoreCase(biome) ? "mining" : "gather";
        return "env:engine:mode=" + mode
            + ":biome=" + biomePolicy
            + ":weather=" + weatherPolicy
            + ":time=" + timePolicy
            + ":altitude=" + altitudePolicy
            + ":cave=" + cavePolicy;
    }
}
