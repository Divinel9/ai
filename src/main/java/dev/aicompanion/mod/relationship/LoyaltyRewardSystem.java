package dev.aicompanion.mod.relationship;

public final class LoyaltyRewardSystem {
    private final LoyaltyScoreCalculator loyaltyScoreCalculator = new LoyaltyScoreCalculator();
    private final RelationshipMilestoneTracker milestoneTracker = new RelationshipMilestoneTracker();

    public RewardPlan plan(double trust, double cooperation, long totalTime, int sharedCombats) {
        double loyalty = this.loyaltyScoreCalculator.calculateLoyalty(trust, cooperation, totalTime, sharedCombats);
        double modifier = this.loyaltyScoreCalculator.getLoyaltyBehaviorModifier(loyalty);
        String reward = this.milestoneTracker.getUnlockedReward(trust);
        return new RewardPlan(loyalty, modifier, reward);
    }

    public record RewardPlan(double loyaltyScore, double behaviorModifier, String rewardCode) {
    }
}
