package dev.aicompanion.mod.gather;

final class TradeZombieCureBonus {
    static final int CURE_DISCOUNT_LEVEL = 5;
    static final long DISCOUNT_DURATION_TICKS = 144000L;
    static final int MAX_CURED_VILLAGERS = 20;
    static final double ZOMBIE_CURE_DISCOUNT = 0.5D;

    private final java.util.Map<String, Long> curedUntilByMerchant = new java.util.HashMap<>();

    double calculateCureBonus(String villagerId, boolean wasCured) {
        if (!wasCured) {
            return 0.0D;
        }
        return ZOMBIE_CURE_DISCOUNT;
    }

    void recordCure(String villagerId, long currentTick) {
        if (villagerId == null || villagerId.isBlank()) {
            return;
        }
        if (this.curedUntilByMerchant.size() >= MAX_CURED_VILLAGERS && !this.curedUntilByMerchant.containsKey(normalize(villagerId))) {
            String oldest = this.curedUntilByMerchant.entrySet().stream()
                .min(java.util.Map.Entry.comparingByValue())
                .map(java.util.Map.Entry::getKey)
                .orElse(null);
            if (oldest != null) {
                this.curedUntilByMerchant.remove(oldest);
            }
        }
        this.curedUntilByMerchant.put(normalize(villagerId), Math.max(0L, currentTick) + DISCOUNT_DURATION_TICKS);
    }

    boolean hasActiveDiscount(String villagerId, long currentTick) {
        return this.curedUntilByMerchant.getOrDefault(normalize(villagerId), Long.MIN_VALUE) > currentTick;
    }

    String emitCode(String villagerId, double discount) {
        return "trade:zombie_cure:merchant="
            + normalize(villagerId)
            + ":discount="
            + String.format(java.util.Locale.ROOT, "%.2f", Math.max(0.0D, discount));
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
