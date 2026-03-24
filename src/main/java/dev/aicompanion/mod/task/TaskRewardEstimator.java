package dev.aicompanion.mod.task;

public final class TaskRewardEstimator {
    public RewardEstimate estimate(CompanionTask task) {
        String domain = TaskSurfaceSupport.domain(task);
        int base = switch (domain) {
            case "combat" -> 80;
            case "build" -> 65;
            case "gather", "farm" -> 55;
            case "explore" -> 60;
            default -> 40;
        };
        int score = TaskRound2Support.clampPercent(base + TaskSurfaceSupport.requestedAmount(task) * 5);
        String tier = score >= 80 ? "high" : (score >= 55 ? "medium" : "low");
        return new RewardEstimate(score, tier, domain);
    }

    public record RewardEstimate(int score, String tier, String rewardType) {
        public String statusCode() {
            return "task:reward:score=" + this.score + ":tier=" + this.tier + ":type=" + this.rewardType;
        }
    }
}
