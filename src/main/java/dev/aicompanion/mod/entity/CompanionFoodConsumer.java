package dev.aicompanion.mod.entity;

public final class CompanionFoodConsumer {
    private static final double HUNGER_THRESHOLD = 0.4D;
    private static final double CRITICAL_THRESHOLD = 0.2D;

    private CompanionFoodConsumer() {}

    public static boolean shouldEat(double healthPercent) {
        return healthPercent <= HUNGER_THRESHOLD * 100.0D;
    }

    public static boolean isCriticallyHungry(double healthPercent) {
        return healthPercent <= CRITICAL_THRESHOLD * 100.0D;
    }

    public static int foodPriority(String foodName) {
        if (foodName == null) return 0;
        return switch (foodName) {
            case "golden_apple" -> 10;
            case "cooked_beef", "cooked_porkchop" -> 8;
            case "bread", "cooked_chicken" -> 6;
            case "apple", "carrot" -> 4;
            case "cookie", "melon_slice" -> 2;
            default -> 1;
        };
    }

    public static double hungerThreshold() {
        return HUNGER_THRESHOLD;
    }
}
