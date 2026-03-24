package dev.aicompanion.mod.gather;

import net.minecraft.util.math.BlockPos;

final class AnimalWeatherProtection {
    static final String WEATHER_THUNDERSTORM = "thunderstorm";

    String assessWeatherRisk(String weatherType, BlockPos penPos, boolean hasShelter) {
        String normalizedWeather = weatherType == null || weatherType.isBlank() ? "clear" : weatherType.toLowerCase(java.util.Locale.ROOT);
        String risk = switch (normalizedWeather) {
            case WEATHER_THUNDERSTORM -> hasShelter ? "watch" : "critical";
            case "rain" -> hasShelter ? "low" : "watch";
            case "snow" -> hasShelter ? "low" : "high";
            default -> "low";
        };
        BlockPos pos = penPos == null ? BlockPos.ORIGIN : penPos;
        return "animal:weather_risk:type=" + normalizedWeather
            + ":risk=" + risk
            + ":shelter=" + hasShelter
            + ":pen=" + pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }
}
