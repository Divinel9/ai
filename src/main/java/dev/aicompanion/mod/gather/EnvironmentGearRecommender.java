package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public final class EnvironmentGearRecommender {
    static final String GEAR_ARMOR_COLD = "gear.leather_armor";
    static final String GEAR_WEAPON_NIGHT = "gear.sword";
    static final String GEAR_TOOL_DESERT = "gear.shovel";

    private EnvironmentGearRecommender() {
    }

    public static List<String> recommend(BiomeDetector.BiomeCategory biome, boolean isSubmerged, boolean isDark) {
        List<String> recommendations = new ArrayList<>();
        if (biome == BiomeDetector.BiomeCategory.NETHER) {
            recommendations.add("env:gear_recommend:fire_resistance_potion");
        }
        if (biome == BiomeDetector.BiomeCategory.SNOW) {
            recommendations.add("env:gear_recommend:leather_boots");
        }
        if (biome == BiomeDetector.BiomeCategory.CAVE || isDark) {
            recommendations.add("env:gear_recommend:torch");
        }
        if (biome == BiomeDetector.BiomeCategory.OCEAN || isSubmerged) {
            recommendations.add("env:gear_recommend:water_breathing_potion");
        }
        return recommendations;
    }

    public static Optional<String> getTopRecommendation(BiomeDetector.BiomeCategory biome) {
        return recommend(biome, false, biome == BiomeDetector.BiomeCategory.CAVE).stream().findFirst();
    }

    public static List<String> recommendGear(String biomeId, String weather, boolean isNight) {
        List<String> gear = new ArrayList<>();
        String normalizedBiome = biomeId == null ? "" : biomeId.toLowerCase(Locale.ROOT);
        String normalizedWeather = weather == null ? "" : weather.toLowerCase(Locale.ROOT);
        if (normalizedBiome.contains("snow") || normalizedBiome.contains("frozen")) {
            gear.add(GEAR_ARMOR_COLD);
        }
        if (normalizedBiome.contains("desert")) {
            gear.add(GEAR_TOOL_DESERT);
        }
        if (normalizedBiome.contains("nether") || normalizedWeather.contains("thunder")) {
            gear.add("gear.shield");
        }
        if (isNight) {
            gear.add(GEAR_WEAPON_NIGHT);
        }
        return gear;
    }
}
