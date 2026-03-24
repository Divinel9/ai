package dev.aicompanion.mod.gather;

final class FarmingWeatherPrep {
    record WeatherPlan(String mode, int waterNeeded) {}

    WeatherPlan plan(boolean raining, int dryBlocks) {
        if (raining) {
            return new WeatherPlan("rain_hold", 0);
        }
        if (dryBlocks > 0) {
            return new WeatherPlan("drought_prep", dryBlocks);
        }
        return new WeatherPlan("stable", 0);
    }

    String emitCode(WeatherPlan plan) {
        WeatherPlan normalized = plan == null ? new WeatherPlan("stable", 0) : plan;
        return "farm:weather:mode=" + normalize(normalized.mode()) + ":water_needed=" + Math.max(0, normalized.waterNeeded());
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "stable" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
