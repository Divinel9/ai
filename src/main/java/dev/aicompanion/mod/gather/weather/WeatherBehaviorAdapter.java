package dev.aicompanion.mod.gather.weather;

public final class WeatherBehaviorAdapter {
    private WeatherBehaviorAdapter() {
    }

    public static String adaptToWeather(String weatherType, boolean hasShelter) {
        String normalized = weatherType == null ? "clear" : weatherType.toLowerCase(java.util.Locale.ROOT);
        return switch (normalized) {
            case "thunder" -> hasShelter ? "env:weather:thunder:action=seek_shelter" : "env:weather:thunder:action=build_emergency_shelter";
            case "rain" -> "env:weather:rain:action=prefer_indoor";
            default -> "env:weather:clear:action=normal";
        };
    }
}
