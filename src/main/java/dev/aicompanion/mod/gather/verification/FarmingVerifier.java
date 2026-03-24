package dev.aicompanion.mod.gather.verification;

import java.util.List;
import java.util.Locale;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.world.biome.Biome;

public final class FarmingVerifier {
    public static final double SUCCESS_THRESHOLD = 0.8D;
    public static final double PARTIAL_THRESHOLD = 0.5D;
    public static final int MIN_CROP_LIGHT_LEVEL = 9;

    public enum CropType {
        WHEAT,
        POTATO,
        CARROT,
        BEETROOT,
        SUGAR_CANE,
        PUMPKIN,
        MELON,
        NETHER_WART,
        COCOA
    }

    public enum FarmFailureCause {
        LOW_LIGHT,
        NO_WATER,
        WRONG_BIOME,
        TRAMPLED,
        MOB_DAMAGE,
        MISSING_SEEDS,
        UNKNOWN
    }

    public record VerificationSummary(String code, double score, FarmFailureCause cause) {
    }

    private String lastStatus = "gather:verify:farming:idle";

    public VerificationSummary verifyHarvestYield(CropType crop, int expected, int actual) {
        double ratio = expected <= 0 ? 1.0D : Math.max(0.0D, actual / (double) expected);
        FarmFailureCause cause = ratio >= PARTIAL_THRESHOLD ? FarmFailureCause.UNKNOWN : FarmFailureCause.MISSING_SEEDS;
        this.lastStatus = "gather:verify:farming:yield:crop=" + normalize(crop) + ":ratio=" + percentage(ratio);
        return new VerificationSummary(this.lastStatus, ratio, cause);
    }

    public VerificationSummary verifyGrowthRate(CropType crop, int plantedCount, int grownCount, long elapsedTicks) {
        double expectedGrowth = plantedCount <= 0 ? 1.0D : Math.min(1.0D, elapsedTicks / 12000.0D);
        double actualGrowth = plantedCount <= 0 ? 1.0D : grownCount / (double) plantedCount;
        double score = clamp(actualGrowth >= expectedGrowth ? 1.0D : actualGrowth / Math.max(expectedGrowth, 0.01D));
        this.lastStatus = "gather:verify:farming:growth:crop=" + normalize(crop) + ":score=" + percentage(score);
        return new VerificationSummary(this.lastStatus, score, score >= PARTIAL_THRESHOLD ? FarmFailureCause.UNKNOWN : FarmFailureCause.LOW_LIGHT);
    }

    public VerificationSummary verifyFarmConstruction(net.minecraft.util.math.BlockPos center, int expectedSize) {
        int safeSize = Math.max(1, expectedSize);
        int area = safeSize * safeSize;
        double score = area >= expectedSize ? 1.0D : area / (double) expectedSize;
        this.lastStatus = "gather:verify:farming:construction:center=" + formatPos(center) + ":size=" + safeSize;
        return new VerificationSummary(this.lastStatus, score, score >= SUCCESS_THRESHOLD ? FarmFailureCause.UNKNOWN : FarmFailureCause.TRAMPLED);
    }

    public VerificationSummary verifyIrrigation(net.minecraft.util.math.BlockPos farmCenter, int hydratedTiles, int totalTiles) {
        double score = totalTiles <= 0 ? 1.0D : hydratedTiles / (double) totalTiles;
        this.lastStatus = "gather:verify:farming:irrigation:center=" + formatPos(farmCenter) + ":hydrated=" + hydratedTiles + ":total=" + totalTiles;
        return new VerificationSummary(this.lastStatus, score, score >= PARTIAL_THRESHOLD ? FarmFailureCause.UNKNOWN : FarmFailureCause.NO_WATER);
    }

    public VerificationSummary verifyAutoHarvest(int cycleCount, List<Integer> yields) {
        List<Integer> safeYields = yields == null ? List.of() : yields;
        double average = safeYields.stream().mapToInt(Integer::intValue).average().orElse(0.0D);
        double latest = safeYields.isEmpty() ? 0.0D : safeYields.get(safeYields.size() - 1);
        double score = average <= 0.0D ? 0.0D : clamp(latest / average);
        this.lastStatus = "gather:verify:farming:auto_harvest:cycles=" + Math.max(0, cycleCount) + ":score=" + percentage(score);
        return new VerificationSummary(this.lastStatus, score, score >= PARTIAL_THRESHOLD ? FarmFailureCause.UNKNOWN : FarmFailureCause.TRAMPLED);
    }

    public FarmFailureCause analyzeFarmingFailure(VerificationSummary result) {
        return result == null ? FarmFailureCause.UNKNOWN : result.cause();
    }

    public VerificationSummary verifyLightLevel(net.minecraft.util.math.BlockPos farmArea, List<Integer> lightLevels) {
        List<Integer> safeLevels = lightLevels == null ? List.of() : lightLevels;
        long okay = safeLevels.stream().filter(level -> level >= MIN_CROP_LIGHT_LEVEL).count();
        double score = safeLevels.isEmpty() ? 0.0D : okay / (double) safeLevels.size();
        this.lastStatus = "gather:verify:farming:light:area=" + formatPos(farmArea) + ":score=" + percentage(score);
        return new VerificationSummary(this.lastStatus, score, score >= PARTIAL_THRESHOLD ? FarmFailureCause.UNKNOWN : FarmFailureCause.LOW_LIGHT);
    }

    public VerificationSummary verifyBiomeCompatibility(CropType crop, RegistryEntry<Biome> biome) {
        String biomeId = biome == null ? "unknown" : biome.toString().toLowerCase(Locale.ROOT);
        boolean compatible = crop != CropType.NETHER_WART || biomeId.contains("nether");
        compatible = compatible && (crop != CropType.COCOA || biomeId.contains("jungle") || biomeId.contains("forest"));
        double score = compatible ? 1.0D : 0.25D;
        this.lastStatus = "gather:verify:farming:biome:crop=" + normalize(crop) + ":biome=" + sanitize(biomeId);
        return new VerificationSummary(this.lastStatus, score, compatible ? FarmFailureCause.UNKNOWN : FarmFailureCause.WRONG_BIOME);
    }

    public String lastStatus() {
        return this.lastStatus;
    }

    private static int percentage(double score) {
        return (int) Math.round(clamp(score) * 100.0D);
    }

    private static double clamp(double value) {
        return Math.max(0.0D, Math.min(1.0D, value));
    }

    private static String normalize(CropType crop) {
        return (crop == null ? CropType.WHEAT : crop).name().toLowerCase(Locale.ROOT);
    }

    private static String formatPos(net.minecraft.util.math.BlockPos pos) {
        return pos == null ? "none" : pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    private static String sanitize(String value) {
        return value == null ? "none" : value.replace(' ', '_').replace(':', '_');
    }
}
