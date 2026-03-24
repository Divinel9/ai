package dev.aicompanion.mod.gather;

final class TradeRiskManager {
    static final double DEATH_RISK_WEIGHT = 0.4D;
    static final double TRAVEL_RISK_WEIGHT = 0.3D;
    static final double MARKET_RISK_WEIGHT = 0.3D;
    static final double MAX_RISK_RATIO = 0.3D;
    static final double MEDIUM_RISK_RATIO = 0.15D;
    static final double RISK_HIGH_THRESHOLD = 0.5D;

    enum RiskLevel { LOW, MEDIUM, HIGH }

    RiskLevel assessRisk(int investment, int budget) {
        if (investment <= 0 || budget <= 0) {
            return RiskLevel.LOW;
        }
        double ratio = investment / (double) budget;
        if (ratio >= MAX_RISK_RATIO) {
            return RiskLevel.HIGH;
        }
        if (ratio >= MEDIUM_RISK_RATIO) {
            return RiskLevel.MEDIUM;
        }
        return RiskLevel.LOW;
    }

    boolean shouldProceed(RiskLevel level) {
        return level != RiskLevel.HIGH;
    }

    String riskStatusCode(RiskLevel level) {
        return "trade:risk:" + level.name().toLowerCase(java.util.Locale.ROOT);
    }

    String assessRisk(String tradeType, int investmentAmount, int currentBalance) {
        double ratio = currentBalance <= 0 ? 1.0D : Math.max(0, investmentAmount) / (double) Math.max(1, currentBalance);
        String level = ratio >= RISK_HIGH_THRESHOLD ? "high" : ratio >= MEDIUM_RISK_RATIO ? "medium" : "low";
        return "trade:risk_assess:type="
            + (tradeType == null || tradeType.isBlank() ? "trade" : tradeType.toLowerCase(java.util.Locale.ROOT))
            + ":ratio="
            + String.format(java.util.Locale.ROOT, "%.2f", ratio)
            + ":level="
            + level;
    }

    double aggregateRisk(double deathRisk, double travelRisk, double marketRisk) {
        return Math.max(0.0D, Math.min(1.0D,
            deathRisk * DEATH_RISK_WEIGHT
                + travelRisk * TRAVEL_RISK_WEIGHT
                + marketRisk * MARKET_RISK_WEIGHT));
    }
}
