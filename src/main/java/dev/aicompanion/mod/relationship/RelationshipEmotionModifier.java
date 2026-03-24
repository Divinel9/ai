package dev.aicompanion.mod.relationship;

import dev.aicompanion.mod.ai.emotion.EmotionState;

public final class RelationshipEmotionModifier {
    static final double HAPPY_GAIN_MULTIPLIER = 1.3D;
    static final double SAD_GAIN_MULTIPLIER = 0.7D;
    static final double AFRAID_GAIN_MULTIPLIER = 1.1D;

    public double adjustGainByEmotion(double baseGain, EmotionState emotion) {
        return switch (emotion == null ? EmotionState.CALM : emotion) {
            case HAPPY -> baseGain * HAPPY_GAIN_MULTIPLIER;
            case SAD -> baseGain * SAD_GAIN_MULTIPLIER;
            case AFRAID, ALERT -> baseGain * AFRAID_GAIN_MULTIPLIER;
            default -> baseGain;
        };
    }
}
