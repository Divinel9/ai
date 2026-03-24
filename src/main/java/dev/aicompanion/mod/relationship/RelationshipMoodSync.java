package dev.aicompanion.mod.relationship;

import dev.aicompanion.mod.ai.emotion.EmotionState;

public final class RelationshipMoodSync {
    public MoodLink sync(EmotionState companion, EmotionState player, double trustRatio) {
        EmotionState companionState = companion == null ? EmotionState.CALM : companion;
        EmotionState playerState = player == null ? EmotionState.CALM : player;
        double resonance = companionState == playerState ? 1.0D : Math.max(0.1D, Math.min(1.0D, trustRatio));
        EmotionState blended = resonance >= 0.8D ? playerState : companionState;
        return new MoodLink(blended, resonance);
    }

    public record MoodLink(EmotionState synchronizedEmotion, double resonance) {
    }
}
