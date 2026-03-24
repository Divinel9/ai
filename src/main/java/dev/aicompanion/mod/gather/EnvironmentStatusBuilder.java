package dev.aicompanion.mod.gather;

public final class EnvironmentStatusBuilder {
    private EnvironmentStatusBuilder() {
    }

    public static String build(
        BiomeDetector.BiomeCategory biome,
        WeatherBehaviorPolicy.WeatherType weather,
        long worldTimeTicks,
        int y
    ) {
        String time = TimeOfDayPolicy.isDaytime(worldTimeTicks) ? "day" : "night";
        String altitude = AltitudeBehaviorPolicy.classify(y).substring("env:altitude:".length());
        return "env:biome=" + safeBiome(biome)
            + ":weather=" + safeWeather(weather)
            + ":time=" + time
            + ":altitude=" + altitude;
    }

    public static String buildMinimal(BiomeDetector.BiomeCategory biome, WeatherBehaviorPolicy.WeatherType weather) {
        return "env:biome=" + safeBiome(biome) + ":weather=" + safeWeather(weather);
    }

    private static String safeBiome(BiomeDetector.BiomeCategory biome) {
        return (biome == null ? BiomeDetector.BiomeCategory.OTHER : biome).name();
    }

    private static String safeWeather(WeatherBehaviorPolicy.WeatherType weather) {
        return (weather == null ? WeatherBehaviorPolicy.WeatherType.CLEAR : weather).name();
    }
}
