package dev.aicompanion.mod.gather;

import java.util.Locale;

final class FarmingWeatherImpact {
    static final double RAIN_GROWTH_BONUS = 0.15D;
    static final double THUNDER_RISK_PENALTY = 0.15D;
    static final double CLEAR_WEATHER_BASELINE = 1.0D;

    double assessWeatherImpact(String weatherType, String cropType) {
        String weather = normalize(weatherType);
        String crop = normalize(cropType);
        if ("rain".equals(weather)) {
            return "wheat".equals(crop) || "potato".equals(crop) ? 1.0D + RAIN_GROWTH_BONUS : 1.0D + (RAIN_GROWTH_BONUS / 2.0D);
        }
        if ("thunder".equals(weather)) {
            return CLEAR_WEATHER_BASELINE - THUNDER_RISK_PENALTY;
        }
        if ("clear".equals(weather)) {
            return CLEAR_WEATHER_BASELINE;
        }
        return 0.95D;
    }

    String recommendedAction(String weatherType) {
        String weather = normalize(weatherType);
        if ("rain".equals(weather)) {
            return "field_work";
        }
        if ("thunder".equals(weather)) {
            return "shelter";
        }
        return "normal";
    }

    String emitCode(String weatherType, String cropType, double impact) {
        return "farm:weather:weather=" + normalize(weatherType)
            + ":crop=" + normalize(cropType)
            + ":impact=" + String.format(Locale.ROOT, "%.2f", Math.max(0.0D, impact));
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "clear" : value.toLowerCase(Locale.ROOT);
    }
}
