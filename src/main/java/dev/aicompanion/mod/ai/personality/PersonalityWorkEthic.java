package dev.aicompanion.mod.ai.personality;

public final class PersonalityWorkEthic {
    public WorkEthicProfile evaluate(PersonalityType type, boolean urgentTask, boolean repetitiveTask) {
        PersonalityType resolved = type == null ? PersonalityType.LOYAL : type;
        double diligence = switch (resolved) {
            case BRAVE -> urgentTask ? 0.9D : 0.6D;
            case CAUTIOUS -> repetitiveTask ? 0.8D : 0.65D;
            case CURIOUS -> repetitiveTask ? 0.45D : 0.75D;
            case LOYAL -> 0.85D;
        };
        return new WorkEthicProfile(resolved, diligence, diligence >= 0.75D);
    }

    public record WorkEthicProfile(PersonalityType type, double diligence, boolean reliable) {
    }
}
