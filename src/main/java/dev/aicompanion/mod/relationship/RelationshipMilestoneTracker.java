package dev.aicompanion.mod.relationship;

import java.util.Optional;

public final class RelationshipMilestoneTracker {
    static final double MILESTONE_ACQUAINTANCE = 20.0D;
    static final double MILESTONE_FRIEND = 50.0D;
    static final double MILESTONE_CLOSE_FRIEND = 80.0D;
    static final double MILESTONE_BEST_FRIEND = 95.0D;
    static final String REWARD_AUTONOMOUS_GATHER = "reward.auto_gather";
    static final String REWARD_COMBAT_ASSIST = "reward.combat_assist";
    static final String REWARD_BUILD_HELP = "reward.build_help";
    private String lastKnownLevel = "stranger";

    public Optional<String> checkMilestone(RelationshipState state) {
        if (state == null) return Optional.empty();
        String currentLevel = state.relationshipLevel();
        if (!currentLevel.equals(this.lastKnownLevel)) {
            boolean levelUp = levelOrdinal(currentLevel) > levelOrdinal(this.lastKnownLevel);
            String code = levelUp
                ? "relationship:level_up:" + currentLevel
                : "relationship:level_down:" + currentLevel;
            this.lastKnownLevel = currentLevel;
            return Optional.of(code);
        }
        return Optional.empty();
    }

    public String getLastKnownLevel() {
        return this.lastKnownLevel;
    }

    public void setLastKnownLevel(String level) {
        this.lastKnownLevel = level == null ? "stranger" : level;
    }

    private static int levelOrdinal(String level) {
        return switch (level) {
            case "best_friend" -> 3;
            case "friend" -> 2;
            case "acquaintance" -> 1;
            default -> 0;
        };
    }

    public String checkMilestone(double trustLevel) {
        if (trustLevel >= MILESTONE_BEST_FRIEND) {
            return "relationship:milestone:best_friend";
        }
        if (trustLevel >= MILESTONE_CLOSE_FRIEND) {
            return "relationship:milestone:close_friend";
        }
        if (trustLevel >= MILESTONE_FRIEND) {
            return "relationship:milestone:friend";
        }
        if (trustLevel >= MILESTONE_ACQUAINTANCE) {
            return "relationship:milestone:acquaintance";
        }
        return "relationship:milestone:stranger";
    }

    public String getUnlockedReward(double trustLevel) {
        if (trustLevel >= MILESTONE_CLOSE_FRIEND) {
            return REWARD_BUILD_HELP;
        }
        if (trustLevel >= MILESTONE_FRIEND) {
            return REWARD_COMBAT_ASSIST;
        }
        if (trustLevel >= MILESTONE_ACQUAINTANCE) {
            return REWARD_AUTONOMOUS_GATHER;
        }
        return "reward.none";
    }
}
