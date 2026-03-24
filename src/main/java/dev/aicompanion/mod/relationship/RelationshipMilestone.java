package dev.aicompanion.mod.relationship;

public final class RelationshipMilestone {
    private final RelationshipMilestoneTracker tracker = new RelationshipMilestoneTracker();

    public MilestoneResult evaluate(RelationshipState state, long dialogueCount) {
        double trust = state == null ? 0.0D : state.trust();
        String trustMilestone = this.tracker.checkMilestone(trust);
        String countMilestone = dialogueCount >= 100 ? "relationship:milestone:dialogue_100"
            : dialogueCount >= 1 ? "relationship:milestone:first_dialogue" : "relationship:milestone:none";
        String unlockedReward = this.tracker.getUnlockedReward(trust);
        return new MilestoneResult(trustMilestone, countMilestone, unlockedReward);
    }

    public record MilestoneResult(String trustMilestone, String countMilestone, String unlockedReward) {
    }
}
