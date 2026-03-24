package dev.aicompanion.mod.ai.personality;

public final class PersonalityLearningSpeed {
    public LearningProfile rate(PersonalityType type, double successRatio, boolean guided) {
        PersonalityType resolved = type == null ? PersonalityType.CURIOUS : type;
        double base = switch (resolved) {
            case BRAVE -> 0.7D;
            case CAUTIOUS -> 0.65D;
            case CURIOUS -> 0.85D;
            case LOYAL -> 0.75D;
        };
        double adjusted = Math.min(1.0D, base + (guided ? 0.1D : 0.0D) + (Math.max(0.0D, Math.min(1.0D, successRatio)) * 0.15D));
        return new LearningProfile(adjusted, adjusted >= 0.8D);
    }

    public record LearningProfile(double speed, boolean fastLearner) {
    }
}
