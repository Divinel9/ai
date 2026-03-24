package dev.aicompanion.mod.gather;

final class TradeFailureAnalyzer {
    enum TradeFailureReason { NO_STOCK, NO_EMERALDS, MERCHANT_GONE, COOLDOWN, INVENTORY_FULL, UNKNOWN }

    TradeFailureReason analyze(boolean noStock, boolean noEmeralds, boolean merchantGone, boolean cooldown, boolean inventoryFull) {
        if (merchantGone) return TradeFailureReason.MERCHANT_GONE;
        if (cooldown) return TradeFailureReason.COOLDOWN;
        if (noStock) return TradeFailureReason.NO_STOCK;
        if (noEmeralds) return TradeFailureReason.NO_EMERALDS;
        if (inventoryFull) return TradeFailureReason.INVENTORY_FULL;
        return TradeFailureReason.UNKNOWN;
    }

    String emitCode(TradeFailureReason reason, String merchantId, String item) {
        TradeFailureReason normalized = reason == null ? TradeFailureReason.UNKNOWN : reason;
        return "trade:failed:reason=" + normalized.name().toLowerCase(java.util.Locale.ROOT)
            + ":merchant=" + normalize(merchantId)
            + ":item=" + normalize(item);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
