package dev.aicompanion.mod.memory;

import java.util.Set;

public final class MemoryWeatherLog {
    private static final Set<String> WEATHER = Set.of("weather", "rain", "storm", "thunder", "snow", "clear");

    public String build(MemorySystem memorySystem) {
        int entries = MemoryAdvancedReportSupport.countByTokens(memorySystem, WEATHER.toArray(String[]::new));
        String top = MemoryAdvancedReportSupport.topToken(memorySystem, WEATHER);
        return "memory:weather_log:entries=" + entries + ":top=" + top + ":latest=" + MemoryAdvancedReportSupport.latestSummary(memorySystem, WEATHER.toArray(String[]::new));
    }
}
