package dev.aicompanion.mod.ai.personality;

public final class PersonalityCompatibility {
    public Compatibility compare(PersonalityType companionType, String playerBehavior, SocialStyle style) {
        PersonalityType resolvedType = companionType == null ? PersonalityType.CURIOUS : companionType;
        String behavior = playerBehavior == null ? "general" : playerBehavior.trim().toLowerCase();
        double score = switch (resolvedType) {
            case BRAVE -> behavior.contains("combat") ? 0.9D : 0.5D;
            case CAUTIOUS -> behavior.contains("safe") || behavior.contains("build") ? 0.85D : 0.45D;
            case CURIOUS -> behavior.contains("explore") ? 0.9D : 0.55D;
            case LOYAL -> behavior.contains("team") || behavior.contains("follow") ? 0.88D : 0.6D;
        };
        if (style == SocialStyle.QUIET) {
            score -= 0.05D;
        } else if (style == SocialStyle.ADAPTIVE) {
            score += 0.05D;
        }
        return new Compatibility(Math.max(0.0D, Math.min(1.0D, score)), resolvedType.name().toLowerCase());
    }

    public record Compatibility(double score, String affinityType) {
    }
}
