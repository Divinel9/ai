package dev.aicompanion.mod.observation;

import dev.aicompanion.mod.observation.scanner.WeatherForecast;

public record WeatherForecastReport(
    String currentWeather,
    String nextWeather,
    long ticksUntilChange,
    int severity,
    boolean shelterRecommended
) {
    public WeatherForecastReport {
        currentWeather = normalizeWeather(currentWeather);
        nextWeather = normalizeWeather(nextWeather);
        ticksUntilChange = Math.max(0L, ticksUntilChange);
        severity = Math.max(0, Math.min(100, severity));
    }

    public static WeatherForecastReport analyze(WeatherForecast.ForecastData data) {
        WeatherForecast forecast = new WeatherForecast();
        String current = data == null ? "clear" : data.currentWeather();
        String next = data == null ? "clear" : data.nextWeather();
        long ticks = data == null ? 0L : data.ticksUntilChange();
        boolean shelter = data != null && data.shelterRecommended();
        int rawSeverity = Math.max(forecast.getSeverity(current), forecast.getSeverity(next));
        int severity = rawSeverity * 40 + (shelter ? 20 : 0);
        return new WeatherForecastReport(current, next, ticks, severity, shelter);
    }

    public String summary() {
        return "current=" + this.currentWeather
            + ",next=" + this.nextWeather
            + ",change_in=" + this.ticksUntilChange
            + ",shelter=" + this.shelterRecommended;
    }

    public String statusCode() {
        return "observation:weather_forecast_report:current=" + this.currentWeather
            + ":next=" + this.nextWeather
            + ":change_in=" + this.ticksUntilChange
            + ":severity=" + this.severity
            + ":shelter=" + this.shelterRecommended;
    }

    private static String normalizeWeather(String weather) {
        if (weather == null || weather.isBlank()) {
            return "clear";
        }
        return weather.trim().toLowerCase(java.util.Locale.ROOT);
    }
}
