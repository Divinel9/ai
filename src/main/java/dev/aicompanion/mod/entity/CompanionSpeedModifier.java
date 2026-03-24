package dev.aicompanion.mod.entity;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.PersonalityType;

public final class CompanionSpeedModifier {
    private static final double BASE_SPEED = 0.28D;

    private CompanionSpeedModifier() {}

    public static double emotionMultiplier(EmotionState state) {
        if (state == null) return 1.0;
        return switch (state) {
            case EXCITED, AFRAID -> 1.2;
            case HAPPY, ALERT -> 1.1;
            case TIRED, SAD -> 0.85;
            case BORED -> 0.9;
            case CALM -> 1.0;
        };
    }

    public static double personalityMultiplier(PersonalityType type) {
        if (type == null) return 1.0;
        return switch (type) {
            case BRAVE -> 1.05;
            case CAUTIOUS -> 0.95;
            case CURIOUS -> 1.1;
            case LOYAL -> 1.0;
        };
    }

    public static double fatigueMultiplier(boolean fatigued) {
        return fatigued ? 0.8 : 1.0;
    }

    public static double calculate(EmotionState emotion, PersonalityType personality, boolean fatigued) {
        return BASE_SPEED * emotionMultiplier(emotion) * personalityMultiplier(personality) * fatigueMultiplier(fatigued);
    }
}
