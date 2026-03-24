package dev.aicompanion.mod.ai.personality;

public final class PersonalityDecisionWeight {
    public DecisionWeight weigh(String action, PersonalityType type, double riskLevel, double loyaltyBias) {
        PersonalityType resolvedType = type == null ? PersonalityType.CURIOUS : type;
        double base = switch (resolvedType) {
            case BRAVE -> 0.8D;
            case CAUTIOUS -> 0.4D;
            case CURIOUS -> 0.6D;
            case LOYAL -> 0.7D;
        };
        double riskModifier = resolvedType == PersonalityType.CAUTIOUS ? -riskLevel : riskLevel * 0.2D;
        double score = Math.max(0.0D, Math.min(1.5D, base + riskModifier + loyaltyBias));
        String rationale = (action == null || action.isBlank() ? "action" : action) + ":" + resolvedType.name().toLowerCase();
        return new DecisionWeight(score, rationale);
    }

    public record DecisionWeight(double score, String rationale) {
    }
}
