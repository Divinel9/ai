package dev.aicompanion.mod.observation;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record PlayerBuildStyleAnalyzer(String style, int paletteVariety, int structuralScore, String dominantMaterial) {
    public PlayerBuildStyleAnalyzer {
        style = style == null || style.isBlank() ? "plain" : style;
        paletteVariety = Math.max(0, paletteVariety);
        structuralScore = Math.max(0, Math.min(100, structuralScore));
        dominantMaterial = ObservationAdapterSupport.normalizeToken(dominantMaterial);
    }

    public static PlayerBuildStyleAnalyzer analyze(List<String> blockIds, int redstoneComponents, int glassCount) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        int wood = 0;
        int stone = 0;
        int decorative = 0;
        if (blockIds != null) {
            for (String blockId : blockIds) {
                String normalized = ObservationAdapterSupport.normalizeToken(blockId);
                counts.merge(normalized, 1, Integer::sum);
                if (normalized.contains("log") || normalized.contains("planks") || normalized.contains("wood")) {
                    wood++;
                } else if (normalized.contains("stone") || normalized.contains("brick") || normalized.contains("deepslate")) {
                    stone++;
                } else if (normalized.contains("glass") || normalized.contains("lantern") || normalized.contains("banner")) {
                    decorative++;
                }
            }
        }
        String style = redstoneComponents >= 4 ? "technical"
            : stone > wood && glassCount >= 4 ? "fortified"
            : wood > stone && decorative >= 2 ? "rustic"
            : decorative >= 5 ? "ornamental"
            : "plain";
        int score = Math.min(100, counts.size() * 8 + redstoneComponents * 6 + glassCount * 3);
        return new PlayerBuildStyleAnalyzer(style, counts.size(), score, ObservationAdapterSupport.dominantKey(counts));
    }

    public String summary() {
        return "style=" + this.style + ",palette=" + this.paletteVariety + ",score=" + this.structuralScore + ",material=" + this.dominantMaterial;
    }

    public String statusCode() {
        return "observation:build_style:style=" + this.style
            + ":palette=" + this.paletteVariety
            + ":score=" + this.structuralScore
            + ":dominant_material=" + this.dominantMaterial;
    }
}
