package dev.aicompanion.mod.gather;

import java.util.HashMap;
import java.util.Map;

final class AnimalProductTracker {
    static final int PRODUCT_TRACKING_MAX_TYPES = 20;
    static final long PRODUCT_WINDOW_TICKS = 24000L;

    private final Map<String, Integer> totalsByProduct = new HashMap<>();
    private final Map<String, Long> lastTickByProduct = new HashMap<>();

    void trackProduct(String animalType, String productType, int count) {
        if (productType == null || productType.isBlank()) {
            return;
        }
        if (!totalsByProduct.containsKey(normalize(productType)) && totalsByProduct.size() >= PRODUCT_TRACKING_MAX_TYPES) {
            return;
        }
        totalsByProduct.merge(normalize(productType), Math.max(0, count), Integer::sum);
        lastTickByProduct.put(normalize(productType), System.currentTimeMillis());
    }

    int getProductTotal(String productType) {
        return totalsByProduct.getOrDefault(normalize(productType), 0);
    }

    String emitCode(String animalType, String productType) {
        return "animal:product:type=" + normalize(animalType)
            + ":product=" + normalize(productType)
            + ":total=" + getProductTotal(productType)
            + ":tracked=" + lastTickByProduct.containsKey(normalize(productType));
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
