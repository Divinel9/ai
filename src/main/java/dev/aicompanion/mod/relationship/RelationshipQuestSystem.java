package dev.aicompanion.mod.relationship;

public final class RelationshipQuestSystem {
    public QuestPlan plan(int trust, int sharedMilestones, boolean urgentNeed) {
        String tier = trust >= 70 ? "bonded" : trust >= 40 ? "trusted" : "early";
        String questType = urgentNeed ? "support" : sharedMilestones >= 3 ? "memory" : "errand";
        return new QuestPlan(tier, questType, trust >= 40 || urgentNeed);
    }

    public record QuestPlan(String tier, String questType, boolean available) {
    }
}
