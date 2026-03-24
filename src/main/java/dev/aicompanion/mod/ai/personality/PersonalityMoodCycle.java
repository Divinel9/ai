package dev.aicompanion.mod.ai.personality;

import dev.aicompanion.mod.ai.emotion.EmotionState;

public final class PersonalityMoodCycle {
    public MoodSnapshot cycle(PersonalityType type, long worldTime, EmotionState baseline) {
        PersonalityType resolved = type == null ? PersonalityType.CURIOUS : type;
        boolean night = (worldTime % 24000L) >= 13000L;
        EmotionState next = switch (resolved) {
            case BRAVE -> night ? EmotionState.ALERT : EmotionState.EXCITED;
            case CAUTIOUS -> night ? EmotionState.AFRAID : EmotionState.CALM;
            case CURIOUS -> night ? EmotionState.ALERT : EmotionState.HAPPY;
            case LOYAL -> baseline == null ? EmotionState.CALM : baseline;
        };
        return new MoodSnapshot(resolved, next, night ? "night" : "day");
    }

    public record MoodSnapshot(PersonalityType type, EmotionState emotion, String phase) {
    }
}
