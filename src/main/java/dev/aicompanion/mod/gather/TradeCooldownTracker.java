package dev.aicompanion.mod.gather;

import java.util.HashMap;
import java.util.Map;

final class TradeCooldownTracker {
    static final int RESTOCK_COOLDOWN_TICKS = 24000;
    static final int COOLDOWN_CHECK_INTERVAL = 200;
    static final int MAX_TRACKED_VILLAGERS = 30;
    static final int DEFAULT_TRADE_COOLDOWN = 6000;

    private final Map<String, Long> cooldownUntil = new HashMap<>();

    void markCooldown(String merchantId, long currentTick) {
        if (this.cooldownUntil.size() >= MAX_TRACKED_VILLAGERS && !this.cooldownUntil.containsKey(normalize(merchantId))) {
            String oldest = this.cooldownUntil.entrySet().stream()
                .min(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(null);
            if (oldest != null) {
                this.cooldownUntil.remove(oldest);
            }
        }
        this.cooldownUntil.put(normalize(merchantId), currentTick + DEFAULT_TRADE_COOLDOWN);
    }

    int getCooldownRemaining(String merchantId, long currentTick) {
        long remaining = this.cooldownUntil.getOrDefault(normalize(merchantId), currentTick) - currentTick;
        return (int) Math.max(0L, remaining);
    }

    boolean canTrade(String merchantId, long currentTick) {
        return getCooldownRemaining(merchantId, currentTick) <= 0;
    }

    String emitCode(String merchantId, long currentTick) {
        return "trade:cooldown:merchant=" + normalize(merchantId) + ":remaining=" + getCooldownRemaining(merchantId, currentTick);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
