package dev.aicompanion.mod.gather;

final class TradeInflationSimulator {
    static final double INFLATION_RATE_BASE = 0.01D;

    double simulateInflation(int totalEmeraldsInCirculation, int tradingVolume) {
        int safeEmeralds = Math.max(0, totalEmeraldsInCirculation);
        int safeVolume = Math.max(0, tradingVolume);
        if (safeEmeralds == 0 || safeVolume == 0) {
            return 0.0D;
        }
        return INFLATION_RATE_BASE * (safeVolume / (double) safeEmeralds);
    }

    String emitCode(double inflationRate) {
        return "trade:inflation:rate=" + String.format(java.util.Locale.ROOT, "%.4f", Math.max(0.0D, inflationRate));
    }
}
