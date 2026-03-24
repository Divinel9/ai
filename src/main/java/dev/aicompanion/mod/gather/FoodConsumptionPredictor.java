package dev.aicompanion.mod.gather;

final class FoodConsumptionPredictor {
    static final long URGENT_TICKS = 6000L;

    long predict(int currentFood, double consumptionPerTick) {
        if (consumptionPerTick <= 0.0D) {
            return Long.MAX_VALUE;
        }
        return Math.max(0L, Math.round(currentFood / consumptionPerTick));
    }

    String emitCode(long remainingTicks) {
        long minutes = remainingTicks == Long.MAX_VALUE ? Long.MAX_VALUE : remainingTicks / 1200L;
        return "food:forecast:remaining_minutes=" + minutes;
    }

    boolean isUrgent(long remainingTicks) {
        return remainingTicks < URGENT_TICKS;
    }
}
