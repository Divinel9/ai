package dev.aicompanion.mod.gather;

import java.util.HashMap;
import java.util.Map;

final class TradeMerchantLevelTracker {
    static final int NOVICE_LEVEL = 1;
    static final int APPRENTICE_LEVEL = 2;
    static final int JOURNEYMAN_LEVEL = 3;
    static final int EXPERT_LEVEL = 4;
    static final int MASTER_LEVEL = 5;
    private final Map<String, Integer> levelByMerchant = new HashMap<>();

    boolean record(String merchantId, int level) {
        String key = normalize(merchantId);
        int previous = this.levelByMerchant.getOrDefault(key, 0);
        this.levelByMerchant.put(key, Math.max(0, level));
        return level > previous;
    }

    int getLevel(String merchantId) {
        return this.levelByMerchant.getOrDefault(normalize(merchantId), 0);
    }

    String emitCode(String merchantId) {
        return "trade:merchant_level:merchant=" + normalize(merchantId) + ":level=" + getLevel(merchantId);
    }

    boolean shouldLevel(String merchantId) {
        return getLevel(merchantId) < MASTER_LEVEL;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
