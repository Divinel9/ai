package dev.aicompanion.mod.gather;

import java.util.Locale;

final class AnimalProductHarvester {
    static final long WOOL_INTERVAL = 12000L;
    static final long MILK_INTERVAL = 6000L;
    static final long EGG_INTERVAL = 2400L;

    boolean shouldHarvest(String productType, long lastHarvestTick, long currentTick) {
        return currentTick - lastHarvestTick >= getInterval(productType);
    }

    long getInterval(String productType) {
        String normalized = normalize(productType);
        return switch (normalized) {
            case "wool" -> WOOL_INTERVAL;
            case "milk" -> MILK_INTERVAL;
            case "egg" -> EGG_INTERVAL;
            default -> 0L;
        };
    }

    String emitHarvestCode(String productType, int count) {
        return "animal:harvest:product=" + normalize(productType) + ":count=" + Math.max(0, count);
    }

    long remainingTicks(String productType, long lastHarvestTick, long currentTick) {
        return Math.max(0L, getInterval(productType) - (currentTick - lastHarvestTick));
    }

    String cooldownStatusCode(String productType, long remainingTicks) {
        return "animal:harvest:cooldown:product=" + normalize(productType) + ":remaining=" + Math.max(0L, remainingTicks);
    }

    String emitShearCode(int count, int wool) {
        return "animal:shear:count=" + Math.max(0, count) + ":wool=" + Math.max(0, wool);
    }

    String emitMilkCode(int count) {
        return "animal:milk:count=" + Math.max(0, count);
    }

    String emitEggCode(int collected) {
        return "animal:eggs:collected=" + Math.max(0, collected);
    }

    private String normalize(String productType) {
        return productType == null || productType.isBlank() ? "product" : productType.toLowerCase(Locale.ROOT);
    }
}
