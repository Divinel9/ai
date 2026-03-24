package dev.aicompanion.mod.ai.emotion;

import java.util.EnumMap;
import java.util.Map;

public final class CompoundEmotionState {
    static final int COMPOUND_MATRIX_SIZE = 8;
    static final double CONTENT_SPEED_MODIFIER = 0.9D;
    static final double BATTLE_READY_ATTACK_MODIFIER = 1.2D;
    static final double ANXIOUS_DEFENSE_MODIFIER = 1.3D;

    public CompoundEmotion resolve(EmotionState primary, EmotionState secondary) {
        EmotionState left = primary == null ? EmotionState.CALM : primary;
        EmotionState right = secondary == null ? EmotionState.CALM : secondary;
        if ((left == EmotionState.HAPPY && right == EmotionState.TIRED) || (left == EmotionState.TIRED && right == EmotionState.HAPPY)) {
            return CompoundEmotion.CONTENT;
        }
        if ((left == EmotionState.ALERT && right == EmotionState.EXCITED) || (left == EmotionState.EXCITED && right == EmotionState.ALERT)) {
            return CompoundEmotion.BATTLE_READY;
        }
        if ((left == EmotionState.SAD && right == EmotionState.TIRED) || (left == EmotionState.TIRED && right == EmotionState.SAD)) {
            return CompoundEmotion.MELANCHOLY;
        }
        if ((left == EmotionState.AFRAID && right == EmotionState.ALERT) || (left == EmotionState.ALERT && right == EmotionState.AFRAID)) {
            return CompoundEmotion.ANXIOUS;
        }
        if ((left == EmotionState.AFRAID && right == EmotionState.CALM) || (left == EmotionState.CALM && right == EmotionState.AFRAID)) {
            return CompoundEmotion.RELIEVED;
        }
        return CompoundEmotion.PEACEFUL;
    }

    public double getBehaviorModifier(CompoundEmotion compound) {
        return switch (compound == null ? CompoundEmotion.PEACEFUL : compound) {
            case CONTENT -> CONTENT_SPEED_MODIFIER;
            case BATTLE_READY -> BATTLE_READY_ATTACK_MODIFIER;
            case ANXIOUS -> ANXIOUS_DEFENSE_MODIFIER;
            case MELANCHOLY -> 0.8D;
            case RELIEVED -> 1.05D;
            case PEACEFUL -> 1.0D;
        };
    }

    public Map<CompoundEmotion, Double> behaviorMatrix() {
        Map<CompoundEmotion, Double> matrix = new EnumMap<>(CompoundEmotion.class);
        for (CompoundEmotion emotion : CompoundEmotion.values()) {
            matrix.put(emotion, getBehaviorModifier(emotion));
        }
        return Map.copyOf(matrix);
    }

    public enum CompoundEmotion {
        CONTENT,
        BATTLE_READY,
        MELANCHOLY,
        ANXIOUS,
        RELIEVED,
        PEACEFUL
    }
}
