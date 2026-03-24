package dev.aicompanion.mod.gather;

import java.util.Locale;

final class ProductCollector {
    static final long COLLECTION_INTERVAL = 6000L;

    boolean shouldCollect(String productType, long lastCollectTick, long currentTick) {
        return currentTick - lastCollectTick >= COLLECTION_INTERVAL;
    }

    String getProductForAnimal(String animalType) {
        if (animalType == null || animalType.isBlank()) {
            return "";
        }
        return switch (animalType.toLowerCase(Locale.ROOT)) {
            case "cow" -> "milk_bucket";
            case "sheep" -> "wool";
            case "chicken" -> "egg";
            default -> "";
        };
    }

    String emitCode(String productType) {
        return "animal:product:collect:" + (productType == null || productType.isBlank() ? "product" : productType.toLowerCase(Locale.ROOT));
    }
}
