package dev.aicompanion.mod.relationship;

public final class LoyaltyScoreCalculator {
    static final double LOYALTY_TRUST_WEIGHT = 0.4D;
    static final double LOYALTY_COOPERATION_WEIGHT = 0.3D;
    static final double LOYALTY_TIME_WEIGHT = 0.15D;
    static final double LOYALTY_COMBAT_WEIGHT = 0.15D;
    static final double HIGH_LOYALTY_THRESHOLD = 80.0D;
    static final double LOW_LOYALTY_THRESHOLD = 30.0D;

    public double calculateLoyalty(double trust, double cooperation, long totalTime, int sharedCombats) {
        double timeScore = Math.min(100.0D, totalTime / 1200.0D);
        double combatScore = Math.min(100.0D, sharedCombats * 10.0D);
        return (trust * LOYALTY_TRUST_WEIGHT)
            + (cooperation * LOYALTY_COOPERATION_WEIGHT)
            + (timeScore * LOYALTY_TIME_WEIGHT)
            + (combatScore * LOYALTY_COMBAT_WEIGHT);
    }

    public double getLoyaltyBehaviorModifier(double loyaltyScore) {
        if (loyaltyScore >= HIGH_LOYALTY_THRESHOLD) {
            return 1.2D;
        }
        if (loyaltyScore <= LOW_LOYALTY_THRESHOLD) {
            return 0.8D;
        }
        return 1.0D;
    }
}
