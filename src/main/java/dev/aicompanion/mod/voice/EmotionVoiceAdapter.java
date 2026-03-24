package dev.aicompanion.mod.voice;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import java.util.LinkedHashMap;
import java.util.Map;

public final class EmotionVoiceAdapter {
    static final double HAPPY_SPEED = 1.3D;
    static final double SAD_SPEED = 1.0D;
    static final double ALERT_SPEED = 1.5D;
    static final double TIRED_SPEED = 0.9D;
    static final int ALERT_MAX_CHARS = 36;
    static final int DEFAULT_MAX_CHARS = NormalVoiceLimiter.NORMAL_MAX_CHARS;
    static final double PITCH_HAPPY = 1.15D;
    static final double PITCH_SAD = 0.85D;
    static final double PITCH_AFRAID = 1.25D;
    static final double PITCH_CALM = 1.0D;
    static final double PITCH_EXCITED = 1.2D;
    static final double PITCH_BORED = 0.9D;
    static final double SPEED_HAPPY = 1.1D;
    static final double SPEED_SAD = 0.85D;
    static final double SPEED_AFRAID = 1.3D;
    static final double SPEED_CALM = 1.0D;
    static final double SPEED_EXCITED = 1.25D;
    static final double SPEED_TIRED = 0.8D;
    static final double EMOTION_VOLUME_AFRAID = 0.9D;
    static final double EMOTION_VOLUME_EXCITED = 1.1D;
    static final String PARAM_PITCH = "pitch";
    static final String PARAM_SPEED = "speed";
    static final String PARAM_VOLUME = "volume";

    public VoiceEmotionParams getVoiceParams(EmotionState state) {
        return switch (state == null ? EmotionState.CALM : state) {
            case HAPPY -> new VoiceEmotionParams(HAPPY_SPEED, "alloy", "tone:cheerful");
            case SAD -> new VoiceEmotionParams(SAD_SPEED, "alloy", "tone:sad");
            case ALERT -> new VoiceEmotionParams(ALERT_SPEED, "alloy", "tone:urgent");
            case TIRED -> new VoiceEmotionParams(TIRED_SPEED, "alloy", "tone:tired");
            case AFRAID -> new VoiceEmotionParams(1.2D, "alloy", "tone:worried");
            case EXCITED -> new VoiceEmotionParams(1.25D, "alloy", "tone:excited");
            default -> new VoiceEmotionParams(1.0D, "alloy", "tone:calm");
        };
    }

    public int getMaxChars(EmotionState state) {
        return (state == EmotionState.ALERT) ? ALERT_MAX_CHARS : DEFAULT_MAX_CHARS;
    }

    public double getPitchForEmotion(EmotionState emotion) {
        return switch (emotion == null ? EmotionState.CALM : emotion) {
            case HAPPY -> PITCH_HAPPY;
            case SAD -> PITCH_SAD;
            case AFRAID, ALERT -> PITCH_AFRAID;
            case EXCITED -> PITCH_EXCITED;
            case BORED, TIRED -> PITCH_BORED;
            default -> PITCH_CALM;
        };
    }

    public double getSpeedForEmotion(EmotionState emotion) {
        return switch (emotion == null ? EmotionState.CALM : emotion) {
            case HAPPY -> SPEED_HAPPY;
            case SAD -> SPEED_SAD;
            case AFRAID, ALERT -> SPEED_AFRAID;
            case EXCITED -> SPEED_EXCITED;
            case TIRED, BORED -> SPEED_TIRED;
            default -> SPEED_CALM;
        };
    }

    public Map<String, Double> buildEmotionTtsParams(EmotionState emotion, double intensity) {
        EmotionState resolvedEmotion = emotion == null ? EmotionState.CALM : emotion;
        double normalizedIntensity = Math.max(0.0D, Math.min(1.0D, intensity));
        double baseVolume = switch (resolvedEmotion) {
            case AFRAID, ALERT -> EMOTION_VOLUME_AFRAID;
            case EXCITED, HAPPY -> EMOTION_VOLUME_EXCITED;
            default -> 1.0D;
        };
        Map<String, Double> params = new LinkedHashMap<>();
        params.put(PARAM_PITCH, getPitchForEmotion(resolvedEmotion) + (normalizedIntensity * 0.1D));
        params.put(PARAM_SPEED, getSpeedForEmotion(resolvedEmotion) + (normalizedIntensity * 0.05D));
        params.put(PARAM_VOLUME, Math.max(0.2D, Math.min(1.25D, baseVolume + ((normalizedIntensity - 0.5D) * 0.2D))));
        return Map.copyOf(params);
    }

    public record VoiceEmotionParams(double speed, String voice, String tone) {
    }
}
