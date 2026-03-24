package dev.aicompanion.mod.gather;

import java.util.Locale;
import java.util.Map;
import net.minecraft.util.math.BlockPos;

final class FarmingBoneMealController {
    static final int BONEMEAL_MIN_STOCK = 5;
    static final int BONE_MEAL_RESERVE_MIN = 8;
    static final int MATURITY_THRESHOLD_FOR_BOOST = 3;
    static final int BONE_MEAL_USE_INTERVAL_TICKS = 10;
    static final int URGENCY_HIGH = 7;
    static final int URGENCY_MEDIUM = 4;

    boolean canUseBoneMeal(int stock) {
        return stock >= BONEMEAL_MIN_STOCK;
    }

    boolean shouldUseBoneMeal(String cropStage, int boneMealCount, int urgency) {
        String safeStage = normalizeStage(cropStage);
        if (!canUseBoneMeal(boneMealCount)) {
            return false;
        }
        if ("mature".equals(safeStage)) {
            return false;
        }
        if ("seedling".equals(safeStage)) {
            return true;
        }
        return "growing".equals(safeStage) && Math.max(0, urgency) >= URGENCY_MEDIUM
            || Math.max(0, urgency) >= URGENCY_HIGH;
    }

    java.util.List<String> getUsagePriority(java.util.List<String> crops, java.util.List<String> stages) {
        java.util.List<String> prioritized = new java.util.ArrayList<>();
        if (crops == null || stages == null) {
            return prioritized;
        }
        for (int i = 0; i < Math.min(crops.size(), stages.size()); i++) {
            String crop = crops.get(i);
            String stage = stages.get(i);
            if (crop == null || crop.isBlank()) {
                continue;
            }
            String normalizedStage = normalizeStage(stage);
            if ("seedling".equals(normalizedStage) || "growing".equals(normalizedStage)) {
                prioritized.add(crop.toLowerCase(Locale.ROOT));
            }
        }
        prioritized.sort(java.util.Comparator.comparingInt(this::estimateGrowthBoost).reversed());
        return prioritized;
    }

    int estimateGrowthBoost(String crop) {
        String safeCrop = crop == null ? "" : crop.toLowerCase(Locale.ROOT);
        return switch (safeCrop) {
            case "beetroot" -> 35;
            case "wheat" -> 28;
            case "carrot", "potato" -> 25;
            default -> 15;
        };
    }

    String emitCode(String cropType, BlockPos pos) {
        String crop = cropType == null || cropType.isBlank() ? "crop" : cropType.toLowerCase(Locale.ROOT);
        String location = pos == null ? "0,0,0" : pos.getX() + "," + pos.getY() + "," + pos.getZ();
        return "farm:bonemeal:crop=" + crop + ":pos=" + location;
    }

    String emitCode(int used, int remaining) {
        return "farm:bonemeal:used=" + Math.max(0, used) + ":remaining=" + Math.max(0, remaining);
    }

    boolean shouldUseBoneMealOnStage(int currentAge, int maxAge, int boneMealCount, int urgency) {
        if (maxAge <= 0 || currentAge >= maxAge || boneMealCount < BONE_MEAL_RESERVE_MIN) {
            return false;
        }
        int remainingStages = Math.max(0, maxAge - currentAge);
        return remainingStages >= MATURITY_THRESHOLD_FOR_BOOST || urgency >= URGENCY_HIGH;
    }

    BlockPos selectLowestMaturityCrop(Map<BlockPos, Integer> ages, Map<BlockPos, Integer> maxAges) {
        if (ages == null || ages.isEmpty() || maxAges == null || maxAges.isEmpty()) {
            return null;
        }
        BlockPos bestPos = null;
        double bestRatio = Double.MAX_VALUE;
        for (Map.Entry<BlockPos, Integer> entry : ages.entrySet()) {
            BlockPos pos = entry.getKey();
            int age = Math.max(0, entry.getValue());
            int maxAge = Math.max(1, maxAges.getOrDefault(pos, 0));
            if (age >= maxAge) {
                continue;
            }
            double ratio = age / (double) maxAge;
            if (ratio < bestRatio) {
                bestRatio = ratio;
                bestPos = pos.toImmutable();
            }
        }
        return bestPos;
    }

    boolean shouldCraftBoneMeal(int boneMealCount, int boneCount) {
        return Math.max(0, boneMealCount) < BONE_MEAL_RESERVE_MIN && Math.max(0, boneCount) > 0;
    }

    String emitReserveCode(int boneMealCount, int boneCount) {
        String status = shouldCraftBoneMeal(boneMealCount, boneCount) ? "craft" : "stable";
        return "farm:bonemeal_reserve:stock=" + Math.max(0, boneMealCount)
            + ":bones=" + Math.max(0, boneCount)
            + ":status=" + status;
    }

    private String normalizeStage(String cropStage) {
        if (cropStage == null || cropStage.isBlank()) {
            return "unknown";
        }
        String normalized = cropStage.toLowerCase(Locale.ROOT);
        if ("ready".equals(normalized)) {
            return "mature";
        }
        if ("sprout".equals(normalized)) {
            return "seedling";
        }
        return normalized;
    }
}
