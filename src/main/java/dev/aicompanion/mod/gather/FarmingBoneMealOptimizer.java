package dev.aicompanion.mod.gather;

import java.util.Locale;
import java.util.Map;
import net.minecraft.util.math.BlockPos;

final class FarmingBoneMealOptimizer {
    static final int MIN_STOCK = 8;
    static final int CRITICAL_REMAINING_STAGES = 3;
    private static final Map<String, Integer> CROP_PRIORITY = Map.of(
        "wheat", 12,
        "carrot", 10,
        "potato", 11,
        "beetroot", 9
    );

    record BoneMealPlan(BlockPos targetPos, String cropType, int priorityScore, long savedTicks, boolean useNow) {}

    boolean shouldFertilize(int growthStage, int maxStage, int boneMealCount) {
        if (boneMealCount < MIN_STOCK || maxStage <= 0) {
            return false;
        }
        int normalizedStage = Math.max(0, growthStage);
        if (normalizedStage >= maxStage) {
            return false;
        }
        return maxStage - normalizedStage >= 2;
    }

    BoneMealPlan plan(
        Map<BlockPos, Integer> ages,
        Map<BlockPos, Integer> maxAges,
        Map<BlockPos, String> cropTypes,
        int boneMealCount,
        FarmingGrowthPredictor growthPredictor
    ) {
        if (ages == null || ages.isEmpty() || maxAges == null || maxAges.isEmpty() || boneMealCount < MIN_STOCK) {
            return new BoneMealPlan(null, "", 0, 0L, false);
        }
        BoneMealPlan bestPlan = null;
        for (Map.Entry<BlockPos, Integer> entry : ages.entrySet()) {
            BlockPos pos = entry.getKey();
            int currentAge = Math.max(0, entry.getValue());
            int maxAge = Math.max(1, maxAges.getOrDefault(pos, 0));
            if (!shouldFertilize(currentAge, maxAge, boneMealCount)) {
                continue;
            }
            String cropType = normalize(cropTypes == null ? "" : cropTypes.getOrDefault(pos, ""));
            int remainingStages = Math.max(0, maxAge - currentAge);
            long remainingTicks = growthPredictor == null
                ? remainingStages * 600L
                : growthPredictor.predictRemainingTicks(cropType, currentAge, maxAge, 12, true, 1.1D);
            long savedTicks = Math.max(200L, remainingTicks / Math.max(1, remainingStages));
            int score = remainingStages * 20 + CROP_PRIORITY.getOrDefault(cropType, 8);
            if (remainingStages >= CRITICAL_REMAINING_STAGES) {
                score += 12;
            }
            BoneMealPlan candidatePlan = new BoneMealPlan(pos.toImmutable(), cropType, score, savedTicks, true);
            if (bestPlan == null || candidatePlan.priorityScore() > bestPlan.priorityScore()) {
                bestPlan = candidatePlan;
            }
        }
        return bestPlan == null ? new BoneMealPlan(null, "", 0, 0L, false) : bestPlan;
    }

    String emitCode(BoneMealPlan plan) {
        BoneMealPlan normalizedPlan = plan == null ? new BoneMealPlan(null, "crop", 0, 0L, false) : plan;
        return "farm:bonemeal_plan:crop=" + normalize(normalizedPlan.cropType())
            + ":saved=" + Math.max(0L, normalizedPlan.savedTicks())
            + ":score=" + Math.max(0, normalizedPlan.priorityScore());
    }

    private String normalize(String cropType) {
        return cropType == null || cropType.isBlank() ? "crop" : cropType.toLowerCase(Locale.ROOT);
    }
}
