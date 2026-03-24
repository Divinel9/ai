package dev.aicompanion.mod.ai.personality;

public final class PersonalityRelationshipModifier {
    static final double LOYAL_TRUST_MULTIPLIER = 1.5D;
    static final double CAUTIOUS_TRUST_MODIFIER = 0.7D;
    static final double DEFAULT_TRUST_MODIFIER = 1.0D;
    static final double BRAVE_RESCUE_BONUS = 1.2D;
    static final double CURIOUS_DISCOVERY_BONUS = 1.1D;
    static final int LOYAL_FOLLOW_DISTANCE = 8;
    static final int DEFAULT_FOLLOW_DISTANCE = 16;

    public double getTrustModifier(PersonalityType type) {
        return switch (resolve(type)) {
            case LOYAL -> LOYAL_TRUST_MULTIPLIER;
            case CAUTIOUS -> CAUTIOUS_TRUST_MODIFIER;
            case BRAVE, CURIOUS -> DEFAULT_TRUST_MODIFIER;
        };
    }

    public double getTrustGainMultiplier(PersonalityType type) {
        return type == PersonalityType.LOYAL ? LOYAL_TRUST_MULTIPLIER : 1.0D;
    }

    public int applyModifier(PersonalityType type, int baseTrustGain) {
        return (int) (baseTrustGain * getTrustModifier(type));
    }

    public int applyContextualModifier(PersonalityType type, int baseTrustGain, boolean protectedPlayer, boolean followedCommand) {
        double modifier = getTrustModifier(type);
        if (protectedPlayer && type == PersonalityType.BRAVE) {
            modifier *= BRAVE_RESCUE_BONUS;
        }
        if (followedCommand && type == PersonalityType.LOYAL) {
            modifier *= LOYAL_TRUST_MULTIPLIER;
        }
        if (!protectedPlayer && !followedCommand && type == PersonalityType.CURIOUS) {
            modifier *= CURIOUS_DISCOVERY_BONUS;
        }
        return (int) Math.round(baseTrustGain * modifier);
    }

    public int getFollowDistance(PersonalityType type) {
        return type == PersonalityType.LOYAL ? LOYAL_FOLLOW_DISTANCE : DEFAULT_FOLLOW_DISTANCE;
    }

    private PersonalityType resolve(PersonalityType type) {
        return type == null ? PersonalityType.BRAVE : type;
    }
}
