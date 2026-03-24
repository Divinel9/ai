package dev.aicompanion.mod.gather;

final class EmergencyFoodReserve {
    static final int MIN_FOOD_RESERVE = 32;

    boolean isLow(int currentFood) {
        return currentFood < MIN_FOOD_RESERVE;
    }

    int getDeficit(int currentFood) {
        return Math.max(0, MIN_FOOD_RESERVE - currentFood);
    }

    String emitCode(int deficit) {
        return "food:reserve_low:deficit=" + Math.max(0, deficit);
    }
}
