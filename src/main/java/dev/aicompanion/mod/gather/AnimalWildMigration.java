package dev.aicompanion.mod.gather;

import java.util.Locale;

final class AnimalWildMigration {
    static final long MIGRATION_CHECK_INTERVAL = 48000L;

    String predictMigration(String biome, long worldTime) {
        String normalizedBiome = normalize(biome);
        long seasonTick = Math.floorMod(worldTime, MIGRATION_CHECK_INTERVAL);
        String pattern = switch (normalizedBiome) {
            case "plains", "forest" -> seasonTick < MIGRATION_CHECK_INTERVAL / 2 ? "grazer_peak" : "grazer_scatter";
            case "jungle" -> "parrot_shift";
            case "taiga" -> "wolf_patrol";
            case "snowy_plains" -> "shelter_drift";
            default -> "ambient_cycle";
        };
        return "animal:migration:biome=" + normalizedBiome + ":pattern=" + pattern + ":tick=" + seasonTick;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(Locale.ROOT);
    }
}
