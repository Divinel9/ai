package dev.aicompanion.mod.task.auto;

import dev.aicompanion.mod.entity.CompanionEntity;

public final class AutoFoodSupplyMonitor {
    public static final int FOOD_LOW_THRESHOLD = 4;
    private static final int FOOD_STABLE_THRESHOLD = 12;

    public FoodSupplyStatus checkFoodSupply(CompanionEntity companion) {
        if (companion == null || companion.getInventoryController() == null) {
            return new FoodSupplyStatus(0, FoodLevel.EMPTY, "food:status:empty");
        }
        int bread = companion.getInventoryController().countMatchingTarget("bread");
        int food = companion.getInventoryController().countMatchingTarget("food");
        int total = bread + food;
        if (total <= 0) {
            return new FoodSupplyStatus(0, FoodLevel.EMPTY, "food:status:empty");
        }
        if (total <= FOOD_LOW_THRESHOLD) {
            return new FoodSupplyStatus(total, FoodLevel.LOW, "food:status:low:count=" + total);
        }
        if (total >= FOOD_STABLE_THRESHOLD) {
            return new FoodSupplyStatus(total, FoodLevel.STABLE, "food:status:stable:count=" + total);
        }
        return new FoodSupplyStatus(total, FoodLevel.OK, "food:status:ok:count=" + total);
    }

    public enum FoodLevel {
        EMPTY,
        LOW,
        OK,
        STABLE
    }

    public record FoodSupplyStatus(int count, FoodLevel level, String statusCode) {
        public FoodSupplyStatus {
            count = Math.max(0, count);
            level = level == null ? FoodLevel.EMPTY : level;
            statusCode = statusCode == null ? "" : statusCode;
        }
    }
}
