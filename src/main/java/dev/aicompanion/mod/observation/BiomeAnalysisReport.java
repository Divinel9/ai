package dev.aicompanion.mod.observation;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public record BiomeAnalysisReport(
    String currentBiome,
    String dominantBiome,
    String dominantFamily,
    int sampleCount,
    int diversity
) {
    public BiomeAnalysisReport {
        currentBiome = normalizeBiome(currentBiome);
        dominantBiome = normalizeBiome(dominantBiome);
        dominantFamily = dominantFamily == null || dominantFamily.isBlank() ? "unknown" : dominantFamily;
        sampleCount = Math.max(0, sampleCount);
        diversity = Math.max(0, diversity);
    }

    public static BiomeAnalysisReport analyze(List<String> biomeIds) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        String current = "unknown";
        if (biomeIds != null) {
            for (String biomeId : biomeIds) {
                String normalized = normalizeBiome(biomeId);
                if (normalized.equals("unknown")) {
                    continue;
                }
                if (current.equals("unknown")) {
                    current = normalized;
                }
                counts.merge(normalized, 1, Integer::sum);
            }
        }
        String dominant = counts.entrySet().stream()
            .max(Map.Entry.<String, Integer>comparingByValue().thenComparing(Map.Entry::getKey))
            .map(Map.Entry::getKey)
            .orElse(current);
        return new BiomeAnalysisReport(current, dominant, inferFamily(dominant), counts.values().stream().mapToInt(Integer::intValue).sum(), counts.size());
    }

    public String summary() {
        return "current=" + this.currentBiome
            + ",dominant=" + this.dominantBiome
            + ",family=" + this.dominantFamily
            + ",diversity=" + this.diversity;
    }

    public String statusCode() {
        return "observation:biome_analysis:current=" + this.currentBiome
            + ":dominant=" + this.dominantBiome
            + ":family=" + this.dominantFamily
            + ":samples=" + this.sampleCount
            + ":diversity=" + this.diversity;
    }

    private static String inferFamily(String biomeId) {
        String normalized = normalizeBiome(biomeId);
        if (normalized.contains("ocean") || normalized.contains("river") || normalized.contains("beach")) {
            return "aquatic";
        }
        if (normalized.contains("snow") || normalized.contains("frozen") || normalized.contains("ice")) {
            return "cold";
        }
        if (normalized.contains("desert") || normalized.contains("badlands") || normalized.contains("savanna")) {
            return "dry";
        }
        if (normalized.contains("jungle") || normalized.contains("forest") || normalized.contains("swamp") || normalized.contains("grove") || normalized.contains("cherry")) {
            return "lush";
        }
        if (normalized.contains("cave") || normalized.contains("deep_dark") || normalized.contains("dripstone")) {
            return "underground";
        }
        return "temperate";
    }

    private static String normalizeBiome(String biomeId) {
        if (biomeId == null || biomeId.isBlank()) {
            return "unknown";
        }
        String normalized = biomeId.trim().toLowerCase(Locale.ROOT);
        if (normalized.contains(":")) {
            normalized = normalized.substring(normalized.indexOf(':') + 1);
        }
        return normalized.replace(' ', '_');
    }
}
