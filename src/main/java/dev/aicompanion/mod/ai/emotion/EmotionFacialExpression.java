package dev.aicompanion.mod.ai.emotion;

import java.util.EnumMap;
import java.util.Map;

/**
 * Stores facial expression data for the companion custom renderer.
 * Maps emotion states to eye and mouth states.
 */
public final class EmotionFacialExpression {

    public enum EyeState {
        OPEN, HALF_CLOSED, WIDE, CLOSED
    }

    public enum MouthState {
        SMILE, FROWN, NEUTRAL, OPEN
    }

    public record FaceData(EyeState eyes, MouthState mouth) {}

    private static final Map<EmotionState, FaceData> FACE_MAP = buildFaceMap();
    private static final FaceData DEFAULT_FACE = new FaceData(EyeState.OPEN, MouthState.NEUTRAL);

    public static FaceData getFace(EmotionState state) {
        return FACE_MAP.getOrDefault(state == null ? EmotionState.CALM : state, DEFAULT_FACE);
    }

    public static EyeState getEyeState(EmotionState state) {
        return getFace(state).eyes();
    }

    public static MouthState getMouthState(EmotionState state) {
        return getFace(state).mouth();
    }

    private static Map<EmotionState, FaceData> buildFaceMap() {
        Map<EmotionState, FaceData> map = new EnumMap<>(EmotionState.class);
        map.put(EmotionState.CALM, new FaceData(EyeState.OPEN, MouthState.NEUTRAL));
        map.put(EmotionState.HAPPY, new FaceData(EyeState.HALF_CLOSED, MouthState.SMILE));
        map.put(EmotionState.SAD, new FaceData(EyeState.HALF_CLOSED, MouthState.FROWN));
        map.put(EmotionState.AFRAID, new FaceData(EyeState.WIDE, MouthState.OPEN));
        map.put(EmotionState.EXCITED, new FaceData(EyeState.WIDE, MouthState.SMILE));
        map.put(EmotionState.ALERT, new FaceData(EyeState.WIDE, MouthState.NEUTRAL));
        map.put(EmotionState.BORED, new FaceData(EyeState.HALF_CLOSED, MouthState.NEUTRAL));
        map.put(EmotionState.TIRED, new FaceData(EyeState.CLOSED, MouthState.OPEN));
        return Map.copyOf(map);
    }
}
