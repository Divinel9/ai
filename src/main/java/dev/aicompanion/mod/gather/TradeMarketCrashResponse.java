package dev.aicompanion.mod.gather;

final class TradeMarketCrashResponse {
    static final double CRASH_THRESHOLD = 0.3D;

    String respondToMarketCrash(double priceDropPercent, int currentBalance) {
        double safeDrop = Math.max(0.0D, priceDropPercent);
        String action = safeDrop >= CRASH_THRESHOLD ? (currentBalance > 32 ? "buy_dip" : "hold") : "stable";
        return "trade:crash_response:drop="
            + String.format(java.util.Locale.ROOT, "%.2f", safeDrop)
            + ":action="
            + action;
    }
}
