package dev.aicompanion.mod.gather;

import java.util.HashMap;
import java.util.Map;

final class TradeReliabilityTracker {
    private final Map<String, Integer> successByMerchant = new HashMap<>();
    private final Map<String, Integer> attemptsByMerchant = new HashMap<>();

    void record(String merchantId, boolean success) {
        String key = normalize(merchantId);
        this.attemptsByMerchant.merge(key, 1, Integer::sum);
        if (success) {
            this.successByMerchant.merge(key, 1, Integer::sum);
        }
    }

    double getReliability(String merchantId) {
        String key = normalize(merchantId);
        int attempts = this.attemptsByMerchant.getOrDefault(key, 0);
        if (attempts <= 0) {
            return 0.0D;
        }
        return this.successByMerchant.getOrDefault(key, 0) / (double) attempts;
    }

    String emitCode(String merchantId) {
        return "trade:reliability:merchant=" + normalize(merchantId)
            + ":value=" + String.format(java.util.Locale.ROOT, "%.2f", getReliability(merchantId));
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
