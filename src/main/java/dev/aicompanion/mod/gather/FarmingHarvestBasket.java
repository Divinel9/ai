package dev.aicompanion.mod.gather;

final class FarmingHarvestBasket {
    static final int DEFAULT_STACK_SIZE = 64;
    static final double SEED_RESERVE_RATIO = 0.3D;
    static final double FOOD_RESERVE_RATIO = 0.4D;
    static final double TRADE_RATIO = 0.3D;

    int calculateCapacity(int inventorySlots, int stackSize) {
        int normalizedSlots = Math.max(0, inventorySlots);
        int normalizedStackSize = stackSize <= 0 ? DEFAULT_STACK_SIZE : stackSize;
        return normalizedSlots * normalizedStackSize;
    }

    String emitCode(int capacity) {
        return "farm:harvest_basket:capacity=" + Math.max(0, capacity);
    }

    java.util.Map<String, Integer> splitHarvest(int totalHarvest) {
        int total = Math.max(0, totalHarvest);
        int seeds = (int) Math.floor(total * SEED_RESERVE_RATIO);
        int food = (int) Math.floor(total * FOOD_RESERVE_RATIO);
        int trade = Math.max(0, total - seeds - food);
        java.util.Map<String, Integer> split = new java.util.LinkedHashMap<>();
        split.put("seed", seeds);
        split.put("food", food);
        split.put("trade", trade);
        return java.util.Map.copyOf(split);
    }
}
