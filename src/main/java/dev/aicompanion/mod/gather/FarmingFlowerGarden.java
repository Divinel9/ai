package dev.aicompanion.mod.gather;

final class FarmingFlowerGarden {
    String emitCode(String flowerType, int beds, int beeBoost) {
        return "farm:flower:type=" + (flowerType == null || flowerType.isBlank() ? "dandelion" : flowerType.toLowerCase(java.util.Locale.ROOT))
            + ":beds=" + Math.max(0, beds)
            + ":bees=" + Math.max(0, beeBoost);
    }
}
