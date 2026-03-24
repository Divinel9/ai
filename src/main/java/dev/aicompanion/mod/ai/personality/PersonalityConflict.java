package dev.aicompanion.mod.ai.personality;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import java.util.Optional;

public final class PersonalityConflict {
    static final String CONFLICT_PREFIX = "personality:conflict:";
    private static final String TOKEN_ENDANGERED = "endangered";
    private static final String TOKEN_FOLLOW = "must_follow";
    private static final String TOKEN_DANGEROUS = "dangerous";
    private static final String TOKEN_RETREAT = "retreat";
    private static final String TOKEN_EXPLORE = "explore";

    public String getConflictStatusCode(PersonalityType type, EmotionState emotion) {
        PersonalityType resolvedType = type == null ? PersonalityType.BRAVE : type;
        EmotionState resolvedEmotion = emotion == null ? EmotionState.CALM : emotion;
        return CONFLICT_PREFIX + resolvedType.name().toLowerCase() + "_" + resolvedEmotion.name().toLowerCase();
    }

    public Optional<String> evaluateConflict(PersonalityType type, String situation) {
        PersonalityType resolvedType = type == null ? PersonalityType.BRAVE : type;
        String normalized = normalize(situation);
        return switch (resolvedType) {
            case BRAVE -> hasToken(normalized, TOKEN_ENDANGERED) || hasToken(normalized, TOKEN_RETREAT)
                ? Optional.of(CONFLICT_PREFIX + "brave_but_endangered")
                : Optional.empty();
            case CAUTIOUS -> hasToken(normalized, TOKEN_FOLLOW)
                ? Optional.of(CONFLICT_PREFIX + "cautious_but_must_follow")
                : Optional.empty();
            case LOYAL -> hasToken(normalized, TOKEN_DANGEROUS)
                ? Optional.of(CONFLICT_PREFIX + "loyal_but_dangerous")
                : Optional.empty();
            case CURIOUS -> hasToken(normalized, TOKEN_DANGEROUS) && hasToken(normalized, TOKEN_EXPLORE)
                ? Optional.of(CONFLICT_PREFIX + "curious_but_dangerous")
                : Optional.empty();
        };
    }

    public boolean hasConflict(PersonalityType type, String situation) {
        return evaluateConflict(type, situation).isPresent();
    }

    private String normalize(String situation) {
        return situation == null ? "" : situation.trim().toLowerCase();
    }

    private boolean hasToken(String normalizedSituation, String token) {
        return normalizedSituation.contains(token);
    }
}
