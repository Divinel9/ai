package dev.aicompanion.mod.voice;

import dev.aicompanion.mod.ai.emotion.EmotionState;

public final class VoiceEmotionToneMapper {
    private static final double PITCH_HAPPY = 1.05D;
    private static final double PITCH_EXCITED = 1.1D;
    private static final double PITCH_SAD = 0.95D;
    private static final double PITCH_TIRED = 0.9D;
    private static final double PITCH_AFRAID = 1.05D;
    private static final double PITCH_ALERT = 1.05D;
    private static final double PITCH_BORED = 0.95D;
    private static final double PITCH_CALM = 1.0D;
    private static final double VOLUME_ALERT = 1.3D;
    private static final double VOLUME_EXCITED = 1.2D;
    private static final double VOLUME_HAPPY = 1.1D;
    private static final double VOLUME_CALM = 1.0D;
    private static final double VOLUME_SAD = 0.8D;
    private static final double VOLUME_TIRED = 0.7D;
    private static final double VOLUME_BORED = 0.85D;
    private static final double VOLUME_AFRAID = 0.9D;
    private static final int PAUSE_SAD = 800;
    private static final int PAUSE_TIRED = 1000;
    private static final int PAUSE_CALM = 500;
    private static final int PAUSE_HAPPY = 300;
    private static final int PAUSE_EXCITED = 200;
    private static final int PAUSE_ALERT = 150;
    private static final int PAUSE_AFRAID = 250;
    private static final int PAUSE_BORED = 700;
    public static final double HIGH_INTENSITY_THRESHOLD = 0.7D;
    public static final double LOW_INTENSITY_THRESHOLD = 0.4D;
    public static final double PRIMARY_WEIGHT = 0.7D;
    public static final double SECONDARY_WEIGHT = 0.3D;

    private VoiceEmotionToneMapper() {
    }

    public static double mapSpeed(EmotionState state) {
        return switch (state == null ? EmotionState.CALM : state) {
            case HAPPY -> 1.05D;
            case SAD -> 0.95D;
            case ALERT -> 1.1D;
            case TIRED -> 0.9D;
            case AFRAID -> 1.05D;
            case EXCITED -> 1.1D;
            case BORED -> 0.95D;
            default -> 1.0D;
        };
    }

    public static String mapVoiceHint(EmotionState state) {
        return "alloy";
    }

    public static double mapPitch(EmotionState state) {
        return switch (state == null ? EmotionState.CALM : state) {
            case HAPPY -> PITCH_HAPPY;
            case EXCITED -> PITCH_EXCITED;
            case SAD -> PITCH_SAD;
            case TIRED -> PITCH_TIRED;
            case AFRAID -> PITCH_AFRAID;
            case ALERT -> PITCH_ALERT;
            case BORED -> PITCH_BORED;
            case CALM -> PITCH_CALM;
        };
    }

    public static double mapVolume(EmotionState state) {
        return switch (state == null ? EmotionState.CALM : state) {
            case ALERT -> VOLUME_ALERT;
            case EXCITED -> VOLUME_EXCITED;
            case HAPPY -> VOLUME_HAPPY;
            case CALM -> VOLUME_CALM;
            case SAD -> VOLUME_SAD;
            case TIRED -> VOLUME_TIRED;
            case BORED -> VOLUME_BORED;
            case AFRAID -> VOLUME_AFRAID;
        };
    }

    public static int mapPauseDuration(EmotionState state) {
        return switch (state == null ? EmotionState.CALM : state) {
            case SAD -> PAUSE_SAD;
            case TIRED -> PAUSE_TIRED;
            case CALM -> PAUSE_CALM;
            case HAPPY -> PAUSE_HAPPY;
            case EXCITED -> PAUSE_EXCITED;
            case ALERT -> PAUSE_ALERT;
            case AFRAID -> PAUSE_AFRAID;
            case BORED -> PAUSE_BORED;
        };
    }

    public static String buildTtsInstruction(EmotionState state, double intensity) {
        EmotionState resolved = state == null ? EmotionState.CALM : state;
        double normalized = Math.max(0.0D, Math.min(1.0D, intensity));
        String adverb = normalized >= HIGH_INTENSITY_THRESHOLD
            ? "very "
            : normalized < LOW_INTENSITY_THRESHOLD ? "slightly " : "";
        return adverb + VoiceEmotionTone.fromUrgency(resolved == EmotionState.ALERT, resolved == EmotionState.HAPPY || resolved == EmotionState.EXCITED).instructionSuffix();
    }

    public static VoiceParams mapCompoundVoice(EmotionState primary, EmotionState secondary) {
        EmotionState main = primary == null ? EmotionState.CALM : primary;
        EmotionState support = secondary == null ? EmotionState.CALM : secondary;
        return new VoiceParams(
            mix(mapSpeed(main), mapSpeed(support)),
            mix(mapPitch(main), mapPitch(support)),
            mix(mapVolume(main), mapVolume(support)),
            mapVoiceHint(main),
            buildTtsInstruction(main, 0.7D)
        );
    }

    private static double mix(double primaryValue, double secondaryValue) {
        return (primaryValue * PRIMARY_WEIGHT) + (secondaryValue * SECONDARY_WEIGHT);
    }

    public record VoiceParams(double speed, double pitch, double volume, String voice, String instruction) {
    }
}
