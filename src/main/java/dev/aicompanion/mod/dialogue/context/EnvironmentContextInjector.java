package dev.aicompanion.mod.dialogue.context;

import java.util.LinkedHashMap;
import java.util.Map;

public final class EnvironmentContextInjector {
    public Map<String, String> inject(Map<String, String> dialogue, String biome, long timeOfDay, String weather) {
        Map<String, String> enriched = new LinkedHashMap<>(dialogue == null ? Map.of() : dialogue);
        enriched.put("env_biome", biome == null ? "unknown" : biome);
        enriched.put("env_time", formatTimeOfDay(timeOfDay));
        enriched.put("env_weather", weather == null ? "clear" : weather);
        return Map.copyOf(enriched);
    }

    public String formatTimeOfDay(long time) {
        long normalized = Math.floorMod(time, 24000L);
        if (normalized <= 6000L) {
            return "morning";
        }
        if (normalized < 12000L) {
            return "afternoon";
        }
        if (normalized < 18000L) {
            return "evening";
        }
        return "night";
    }
}
