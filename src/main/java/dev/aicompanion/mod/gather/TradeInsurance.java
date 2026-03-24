package dev.aicompanion.mod.gather;

final class TradeInsurance {
    static final double PREMIUM_RATE = 0.05D;
    static final double COVERAGE_RATE = 0.8D;
    static final int MIN_INSURED_VALUE = 10;

    int calculatePremium(int tradeValue) {
        return (int) Math.round(Math.max(0, tradeValue) * PREMIUM_RATE);
    }

    int claim(int lossAmount, boolean insured) {
        if (!insured) {
            return 0;
        }
        return (int) Math.round(Math.max(0, lossAmount) * COVERAGE_RATE);
    }

    boolean isWorthInsuring(int tradeValue) {
        return tradeValue > MIN_INSURED_VALUE;
    }

    String insuranceStatusCode(int tradeValue) {
        return "trade:insurance:premium=" + calculatePremium(tradeValue) + ":value=" + Math.max(0, tradeValue);
    }
}
