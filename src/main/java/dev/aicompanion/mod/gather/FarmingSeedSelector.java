package dev.aicompanion.mod.gather;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

final class FarmingSeedSelector {
    record SeedPlan(String cropType, int score, long growthTicks, String reason) {}

    private final CropSelectionAI cropSelectionAI = new CropSelectionAI();
    private final FarmingCropRotation farmingCropRotation = new FarmingCropRotation();
    private final FarmingGrowthPredictor farmingGrowthPredictor = new FarmingGrowthPredictor();
    private final FarmingSoilQualityAnalyzer farmingSoilQualityAnalyzer = new FarmingSoilQualityAnalyzer();

    SeedPlan select(Map<String, Integer> seedStock, Map<String, Integer> foodInventory, String previousCrop, int lightLevel, int moisture, boolean hydrated) {
        Map<String, Integer> safeSeedStock = seedStock == null ? Map.of() : seedStock;
        FarmingSoilQualityAnalyzer.SoilQualityReport soil = this.farmingSoilQualityAnalyzer.analyze(moisture, lightLevel, true, hydrated, previousCrop);
        String preferred = this.cropSelectionAI.recommend(foodInventory == null ? Map.of() : foodInventory, !this.cropSelectionAI.isFoodShortage(foodInventory));
        Map<String, Long> growthByCrop = new LinkedHashMap<>();
        growthByCrop.put("wheat", this.farmingGrowthPredictor.predictRemainingTicks("wheat", 0, 7, lightLevel, hydrated, soil.growthModifier()));
        growthByCrop.put("carrot", this.farmingGrowthPredictor.predictRemainingTicks("carrot", 0, 7, lightLevel, hydrated, soil.growthModifier()));
        growthByCrop.put("potato", this.farmingGrowthPredictor.predictRemainingTicks("potato", 0, 7, lightLevel, hydrated, soil.growthModifier()));
        growthByCrop.put("beetroot", this.farmingGrowthPredictor.predictRemainingTicks("beetroot", 0, 3, lightLevel, hydrated, soil.growthModifier()));
        FarmingCropRotation.RotationPlan rotationPlan = this.farmingCropRotation.plan(java.util.List.of(normalizeCrop(previousCrop)), previousCrop, soil, growthByCrop, 0L);

        SeedPlan best = null;
        for (String crop : growthByCrop.keySet()) {
            int stock = safeSeedStock.getOrDefault(seedKey(crop), safeSeedStock.getOrDefault(crop, 0));
            int score = stock * 4;
            if (crop.equals(rotationPlan.cropType())) {
                score += rotationPlan.score();
            }
            if (crop.equals(preferred)) {
                score += 18;
            }
            if (crop.equals(this.farmingSoilQualityAnalyzer.preferredCrop(previousCrop, soil))) {
                score += 12;
            }
            long growthTicks = growthByCrop.get(crop);
            score += (int) Math.max(0L, 6000L - Math.min(6000L, growthTicks)) / 150;
            SeedPlan candidate = new SeedPlan(crop, score, growthTicks, crop.equals(preferred) ? "inventory_food_balance" : rotationPlan.reason());
            if (best == null || candidate.score() > best.score()) {
                best = candidate;
            }
        }
        return best == null ? new SeedPlan("wheat", 0, 0L, "fallback") : best;
    }

    String emitCode(SeedPlan plan) {
        SeedPlan resolved = plan == null ? new SeedPlan("wheat", 0, 0L, "fallback") : plan;
        return "farm:seed_select:crop=" + normalizeCrop(resolved.cropType())
            + ":score=" + resolved.score()
            + ":growth=" + Math.max(0L, resolved.growthTicks())
            + ":reason=" + normalizeReason(resolved.reason());
    }

    private String seedKey(String cropType) {
        return "wheat".equals(normalizeCrop(cropType)) ? "wheat_seeds" : normalizeCrop(cropType) + "_seeds";
    }

    private String normalizeCrop(String cropType) {
        return cropType == null || cropType.isBlank() ? "wheat" : cropType.toLowerCase(Locale.ROOT);
    }

    private String normalizeReason(String reason) {
        return reason == null || reason.isBlank() ? "fallback" : reason.toLowerCase(Locale.ROOT);
    }
}
