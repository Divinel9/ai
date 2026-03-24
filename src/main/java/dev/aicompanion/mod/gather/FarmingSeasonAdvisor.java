package dev.aicompanion.mod.gather;

import java.util.Locale;

final class FarmingSeasonAdvisor {
    static final long SEASON_TICKS = 168000L;
    static final int SEASON_LENGTH_DAYS = 30;
    static final double SPRING_GROWTH_BONUS = 0.2D;
    static final double WINTER_GROWTH_PENALTY = 0.3D;
    static final int SEASON_COUNT = 4;
    private static final String WEATHER_RAIN = "rain";
    private static final String CROP_WHEAT = "wheat";
    private static final String CROP_POTATO = "potato";
    private static final String CROP_CARROT = "carrot";
    private static final String CROP_BEETROOT = "beetroot";

    String recommendCrop(String biome, String weather) {
        String normalizedBiome = normalize(biome);
        String normalizedWeather = normalize(weather);
        if (normalizedWeather.contains(WEATHER_RAIN)) {
            return CROP_POTATO;
        }
        if (normalizedBiome.contains("river") || normalizedBiome.contains("swamp")) {
            return CROP_BEETROOT;
        }
        if (normalizedBiome.contains("plains")) {
            return CROP_WHEAT;
        }
        if (normalizedBiome.contains("forest")) {
            return CROP_CARROT;
        }
        return CROP_WHEAT;
    }

    String selectSeasonalCrop(long worldTime, String biome) {
        String normalizedBiome = normalize(biome);
        int season = (int) Math.floorMod(worldTime / SEASON_TICKS, 4L);
        return switch (season) {
            case 0 -> normalizedBiome.contains("desert") ? CROP_BEETROOT : CROP_WHEAT;
            case 1 -> normalizedBiome.contains("plains") ? CROP_CARROT : CROP_WHEAT;
            case 2 -> CROP_POTATO;
            default -> normalizedBiome.contains("snow") || normalizedBiome.contains("frozen") ? CROP_BEETROOT : CROP_WHEAT;
        };
    }

    String emitCode(String cropType, String weather) {
        return "farm:season:crop=" + normalize(cropType) + ":weather=" + normalize(weather);
    }

    int currentSeasonIndex(long worldTime) {
        return (int) Math.floorMod(worldTime / SEASON_TICKS, SEASON_COUNT);
    }

    double seasonGrowthModifier(long worldTime) {
        return switch (currentSeasonIndex(worldTime)) {
            case 0 -> 1.0D + SPRING_GROWTH_BONUS;
            case 3 -> 1.0D - WINTER_GROWTH_PENALTY;
            default -> 1.0D;
        };
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(Locale.ROOT);
    }
}
