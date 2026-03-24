package dev.aicompanion.mod.gather;

import java.util.Map;

final class FarmingAdvancedPlannerCore {
    private final FarmingYieldPredictor yieldPredictor = new FarmingYieldPredictor();
    private final FarmingCropValueRanker cropValueRanker = new FarmingCropValueRanker();
    private final FarmingWeatherImpact weatherImpact = new FarmingWeatherImpact();
    private final FarmingCropDiversifier cropDiversifier = new FarmingCropDiversifier();

    int automationScore(String cropType, int fieldArea, double soilQuality, String weatherType, int lightLevel) {
        int yield = this.yieldPredictor.predictYield(cropType, fieldArea, soilQuality);
        double weather = this.weatherImpact.assessWeatherImpact(weatherType, cropType);
        double valueScore = this.cropValueRanker.scoreCrop(cropType, yield / 8.0D, yield / 10.0D, weather * 10.0D, yield / 4.0D);
        double lightFactor = 0.5D + Math.max(0.0D, Math.min(1.0D, lightLevel / 15.0D));
        return Math.max(0, Math.min(100, (int) Math.round(valueScore * Math.max(0.2D, soilQuality) * weather * lightFactor)));
    }

    String healthBand(double soilQuality, int hydration, int lightLevel, int pests) {
        double score = Math.max(0.0D, soilQuality) * 50.0D
            + Math.max(0, hydration) * 8.0D
            + Math.max(0, lightLevel) * 2.0D
            - Math.max(0, pests) * 12.0D;
        if (score >= 85.0D) {
            return "thriving";
        }
        if (score >= 60.0D) {
            return "stable";
        }
        if (score >= 35.0D) {
            return "stressed";
        }
        return "failing";
    }

    String season(long worldTime) {
        long cycle = Math.floorMod(worldTime, 96000L);
        if (cycle < 24000L) {
            return "spring";
        }
        if (cycle < 48000L) {
            return "summer";
        }
        if (cycle < 72000L) {
            return "autumn";
        }
        return "winter";
    }

    int waterUrgency(int dryPlots, int waterSources) {
        return Math.max(0, Math.min(100, Math.max(0, dryPlots) * 15 - Math.max(0, waterSources) * 10));
    }

    double diversity(Map<String, Integer> cropCounts) {
        return this.cropDiversifier.trackDiversity(cropCounts);
    }

    String weatherImpactCode(String weatherType, String cropType) {
        double impact = this.weatherImpact.assessWeatherImpact(weatherType, cropType);
        return this.weatherImpact.emitCode(weatherType, cropType, impact);
    }
}
