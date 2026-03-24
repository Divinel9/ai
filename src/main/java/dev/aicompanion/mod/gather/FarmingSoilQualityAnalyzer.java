package dev.aicompanion.mod.gather;

import java.util.Locale;
import java.util.Map;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;

final class FarmingSoilQualityAnalyzer {
    static final int MAX_SCORE = 100;
    static final int FARMLAND_BASE_SCORE = 36;
    static final int MOISTURE_POINT_FACTOR = 5;
    static final int HYDRATED_BONUS = 12;
    static final int LIGHT_POINT_FACTOR = 2;
    static final int IDEAL_LIGHT_LEVEL = 12;
    static final int RICH_THRESHOLD = 80;
    static final int STABLE_THRESHOLD = 60;
    static final int RECOVERING_THRESHOLD = 40;
    private static final int DEFAULT_LIGHT_LEVEL = 8;
    private static final int WATER_SCAN_RADIUS = 4;
    private static final Map<String, Integer> CROP_AFFINITY = Map.of(
        "wheat", 4,
        "carrot", 7,
        "potato", 9,
        "beetroot", 5
    );

    record SoilQualityReport(int score, String band, double growthModifier, boolean farmland, boolean hydrated, int moisture, int lightLevel) {}

    SoilQualityReport analyze(ServerWorld world, BlockPos farmlandPos, String cropType) {
        if (world == null || farmlandPos == null) {
            return analyze(0, DEFAULT_LIGHT_LEVEL, false, false, cropType);
        }
        BlockState state = world.getBlockState(farmlandPos);
        boolean farmland = state.isOf(Blocks.FARMLAND);
        int moisture = farmland && state.contains(Properties.MOISTURE) ? state.get(Properties.MOISTURE) : 0;
        int lightLevel = Math.max(0, world.getLightLevel(farmlandPos.up()));
        boolean hydrated = moisture > 0 || isNearWater(world, farmlandPos);
        return analyze(moisture, lightLevel, farmland, hydrated, cropType);
    }

    SoilQualityReport analyze(int moisture, int lightLevel, boolean farmland, boolean hydrated, String cropType) {
        int normalizedMoisture = Math.max(0, Math.min(7, moisture));
        int normalizedLight = Math.max(0, Math.min(IDEAL_LIGHT_LEVEL, lightLevel));
        int score = farmland ? FARMLAND_BASE_SCORE : 10;
        score += normalizedMoisture * MOISTURE_POINT_FACTOR;
        score += normalizedLight * LIGHT_POINT_FACTOR;
        if (hydrated) {
            score += HYDRATED_BONUS;
        }
        score += CROP_AFFINITY.getOrDefault(normalize(cropType), 0);
        int normalizedScore = Math.max(0, Math.min(MAX_SCORE, score));
        return new SoilQualityReport(
            normalizedScore,
            bandFor(normalizedScore),
            growthModifierFor(normalizedScore),
            farmland,
            hydrated,
            normalizedMoisture,
            normalizedLight
        );
    }

    String preferredCrop(String currentCrop, SoilQualityReport report) {
        SoilQualityReport normalizedReport = report == null ? analyze(0, DEFAULT_LIGHT_LEVEL, false, false, currentCrop) : report;
        String current = normalize(currentCrop);
        if ("rich".equals(normalizedReport.band())) {
            return normalizedReport.score() >= 90 ? "potato" : "carrot";
        }
        if ("stable".equals(normalizedReport.band())) {
            return current.isBlank() || "crop".equals(current) ? "wheat" : current;
        }
        if ("recovering".equals(normalizedReport.band())) {
            return "beetroot";
        }
        return "wheat";
    }

    String emitCode(String cropType, SoilQualityReport report) {
        SoilQualityReport normalizedReport = report == null ? analyze(0, DEFAULT_LIGHT_LEVEL, false, false, cropType) : report;
        return "farm:soil_quality:crop=" + normalize(cropType)
            + ":band=" + normalizedReport.band()
            + ":score=" + normalizedReport.score();
    }

    private String bandFor(int score) {
        if (score >= RICH_THRESHOLD) {
            return "rich";
        }
        if (score >= STABLE_THRESHOLD) {
            return "stable";
        }
        if (score >= RECOVERING_THRESHOLD) {
            return "recovering";
        }
        return "poor";
    }

    private double growthModifierFor(int score) {
        return Math.max(0.65D, Math.min(1.3D, 0.65D + (score / 100.0D * 0.65D)));
    }

    private boolean isNearWater(ServerWorld world, BlockPos farmlandPos) {
        for (BlockPos pos : BlockPos.iterate(
            farmlandPos.add(-WATER_SCAN_RADIUS, -1, -WATER_SCAN_RADIUS),
            farmlandPos.add(WATER_SCAN_RADIUS, 1, WATER_SCAN_RADIUS)
        )) {
            if (world.getBlockState(pos).isOf(Blocks.WATER)) {
                return true;
            }
        }
        return false;
    }

    private String normalize(String cropType) {
        return cropType == null || cropType.isBlank() ? "crop" : cropType.toLowerCase(Locale.ROOT);
    }
}
