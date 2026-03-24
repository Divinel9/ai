package dev.aicompanion.mod.gather;

final class TradeSettings {
    static final int DEFAULT_MAX_TRADES_PER_DAY = 20;
    static final int DEFAULT_MIN_EMERALD_RESERVE = 5;
    static final int DEFAULT_PRICE_THRESHOLD = 12;
    static final boolean DEFAULT_AUTO_TRADE_ENABLED = true;

    record Settings(String mode, boolean reserveEnabled, boolean cautiousAlerts) {}

    private int priceThreshold = DEFAULT_PRICE_THRESHOLD;
    private boolean autoTradeEnabled = DEFAULT_AUTO_TRADE_ENABLED;

    int getMaxTradesPerDay() {
        return DEFAULT_MAX_TRADES_PER_DAY;
    }

    int getMinEmeraldReserve() {
        return DEFAULT_MIN_EMERALD_RESERVE;
    }

    boolean getAutoTradeEnabled() {
        return autoTradeEnabled;
    }

    void setPriceThreshold(int threshold) {
        this.priceThreshold = Math.max(1, threshold);
    }

    int getPriceThreshold() {
        return priceThreshold;
    }

    String emitCode(int maxTrades, int reserve) {
        return "trade:settings:max_trades=" + Math.max(0, maxTrades) + ":reserve=" + Math.max(0, reserve);
    }

    Settings current(int balance, boolean hasRareOffer) {
        String mode = balance < 8 ? "conserve" : balance > 24 ? "expand" : "balanced";
        return new Settings(mode, balance >= 16, hasRareOffer);
    }

    String emitCode(Settings settings) {
        Settings normalized = settings == null ? new Settings("balanced", false, false) : settings;
        return "trade:settings:mode=" + normalized.mode()
            + ":reserve=" + normalized.reserveEnabled()
            + ":alerts=" + normalized.cautiousAlerts();
    }
}
