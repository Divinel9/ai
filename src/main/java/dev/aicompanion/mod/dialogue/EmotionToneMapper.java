package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.emotion.CompoundEmotionState;
import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import dev.aicompanion.mod.voice.VoiceEmotionTone;
import java.util.Locale;

public final class EmotionToneMapper {
    static final String TONE_PREFIX = "dialogue:tone:";
    public static final String VARIANT_HAPPY = "tone.happy";
    public static final String VARIANT_SAD = "tone.sad";
    public static final String VARIANT_AFRAID = "tone.afraid";
    public static final String VARIANT_BORED = "tone.bored";
    public static final String VARIANT_CALM = "tone.calm";
    public static final double TONE_INTENSITY_RAMP_TICKS = 200.0D;
    private static final double LENGTH_HAPPY = 1.2D;
    private static final double LENGTH_EXCITED = 1.3D;
    private static final double LENGTH_SAD = 0.8D;
    private static final double LENGTH_TIRED = 0.6D;
    private static final double LENGTH_AFRAID = 0.5D;
    private static final double LENGTH_ALERT = 0.4D;
    private static final double LENGTH_BORED = 0.7D;
    private static final double LENGTH_CALM = 1.0D;
    private static final double SPEED_ALERT = 1.4D;
    private static final double SPEED_EXCITED = 1.3D;
    private static final double SPEED_HAPPY = 1.1D;
    private static final double SPEED_CALM = 1.0D;
    private static final double SPEED_SAD = 0.85D;
    private static final double SPEED_TIRED = 0.75D;
    private static final double SPEED_BORED = 0.9D;
    private static final double SPEED_AFRAID = 1.2D;
    private static final double EXCLAMATION_HAPPY = 0.3D;
    private static final double EXCLAMATION_EXCITED = 0.5D;
    private static final double EXCLAMATION_AFRAID = 0.4D;
    private static final double EXCLAMATION_ALERT = 0.2D;
    private static final double EXCLAMATION_SAD = 0.05D;
    private static final double EXCLAMATION_TIRED = 0.02D;
    private static final double EXCLAMATION_BORED = 0.05D;
    private static final double EXCLAMATION_CALM = 0.1D;
    private static final String TONE_GENTLE = TONE_PREFIX + "gentle";
    private static final String TONE_MELLOW = TONE_PREFIX + "mellow";
    private static final String TONE_CALM_HAPPY = TONE_PREFIX + "calm_happy";
    private static final String TONE_URGENT = TONE_PREFIX + "urgent";
    private static final String TONE_WARY = TONE_PREFIX + "wary";
    public static final double LEVEL_MID_THRESHOLD = 0.33D;
    public static final double LEVEL_HIGH_THRESHOLD = 0.66D;

    private EmotionToneMapper() {
    }

    public static String getTone(EmotionState state) {
        EmotionState resolved = state == null ? EmotionState.CALM : state;
        return switch (resolved) {
            case CALM -> TONE_PREFIX + "calm";
            case HAPPY -> TONE_PREFIX + "happy";
            case SAD -> TONE_PREFIX + "sad";
            case ALERT -> TONE_PREFIX + "alert";
            case AFRAID -> TONE_PREFIX + "afraid";
            case EXCITED -> TONE_PREFIX + "excited";
            case BORED -> TONE_PREFIX + "bored";
            case TIRED -> TONE_PREFIX + "tired";
        };
    }

    public static String mapToToneCode(String emotionState) {
        String normalized = emotionState == null ? "" : emotionState.toUpperCase(Locale.ROOT);
        if (normalized.isBlank()) {
            return getTone(EmotionState.CALM);
        }
        try {
            return getTone(EmotionState.valueOf(normalized));
        } catch (IllegalArgumentException ignored) {
            return getTone(EmotionState.CALM);
        }
    }

    public static VoiceEmotionTone toVoiceEmotionTone(String toneCode) {
        return switch (toneCode == null ? "" : toneCode) {
            case "tone:cheerful", "dialogue:tone:happy" -> VoiceEmotionTone.CHEERFUL;
            case "tone:urgent", "dialogue:tone:alert" -> VoiceEmotionTone.URGENT;
            case "tone:worried", "dialogue:tone:afraid" -> VoiceEmotionTone.WORRIED;
            case "tone:tired", "dialogue:tone:tired" -> VoiceEmotionTone.TIRED;
            case "tone:sad", "dialogue:tone:sad" -> VoiceEmotionTone.SAD;
            case "tone:excited", "dialogue:tone:excited" -> VoiceEmotionTone.EXCITED;
            default -> VoiceEmotionTone.CALM;
        };
    }

    public static String mapEmotionToResponseVariant(EmotionState emotion) {
        EmotionState resolved = emotion == null ? EmotionState.CALM : emotion;
        return switch (resolved) {
            case HAPPY, EXCITED -> VARIANT_HAPPY;
            case SAD -> VARIANT_SAD;
            case AFRAID, ALERT -> VARIANT_AFRAID;
            case BORED, TIRED -> VARIANT_BORED;
            case CALM -> VARIANT_CALM;
        };
    }

    public static double getToneIntensity(EmotionState emotion, double emotionDuration) {
        EmotionState resolved = emotion == null ? EmotionState.CALM : emotion;
        double base = switch (resolved) {
            case EXCITED, ALERT -> 0.8D;
            case HAPPY, AFRAID -> 0.7D;
            case SAD, BORED, TIRED -> 0.5D;
            case CALM -> 0.4D;
        };
        double ramp = Math.min(1.0D, Math.max(0.0D, emotionDuration / TONE_INTENSITY_RAMP_TICKS));
        return Math.min(1.0D, base * ramp + 0.1D);
    }

    public static double getResponseLengthMultiplier(EmotionState emotion) {
        return switch (emotion == null ? EmotionState.CALM : emotion) {
            case HAPPY -> LENGTH_HAPPY;
            case EXCITED -> LENGTH_EXCITED;
            case SAD -> LENGTH_SAD;
            case TIRED -> LENGTH_TIRED;
            case AFRAID -> LENGTH_AFRAID;
            case ALERT -> LENGTH_ALERT;
            case BORED -> LENGTH_BORED;
            case CALM -> LENGTH_CALM;
        };
    }

    public static double getSpeechSpeedMultiplier(EmotionState emotion) {
        return switch (emotion == null ? EmotionState.CALM : emotion) {
            case ALERT -> SPEED_ALERT;
            case EXCITED -> SPEED_EXCITED;
            case HAPPY -> SPEED_HAPPY;
            case CALM -> SPEED_CALM;
            case SAD -> SPEED_SAD;
            case TIRED -> SPEED_TIRED;
            case BORED -> SPEED_BORED;
            case AFRAID -> SPEED_AFRAID;
        };
    }

    public static double getExclamationRate(EmotionState emotion) {
        return switch (emotion == null ? EmotionState.CALM : emotion) {
            case HAPPY -> EXCLAMATION_HAPPY;
            case EXCITED -> EXCLAMATION_EXCITED;
            case AFRAID -> EXCLAMATION_AFRAID;
            case ALERT -> EXCLAMATION_ALERT;
            case SAD -> EXCLAMATION_SAD;
            case TIRED -> EXCLAMATION_TIRED;
            case BORED -> EXCLAMATION_BORED;
            case CALM -> EXCLAMATION_CALM;
        };
    }

    public static String getLlmToneInstruction(EmotionState emotion) {
        return switch (emotion == null ? EmotionState.CALM : emotion) {
            case HAPPY -> "Respond with warm, upbeat energy.";
            case EXCITED -> "Respond with energetic, animated enthusiasm.";
            case SAD -> "Respond softly, with restraint and melancholy.";
            case TIRED -> "Respond briefly and with lower energy.";
            case AFRAID -> "Respond with caution and worry.";
            case ALERT -> "Respond urgently, clearly, and with tactical focus.";
            case BORED -> "Respond with mild dryness and restrained interest.";
            case CALM -> "Respond with a steady and grounded tone.";
        };
    }

    public static String mapCompoundTone(EmotionState primary, EmotionState secondary) {
        CompoundEmotionState.CompoundEmotion compound = new CompoundEmotionState().resolve(primary, secondary);
        return switch (compound) {
            case CONTENT -> TONE_GENTLE;
            case BATTLE_READY -> TONE_URGENT;
            case MELANCHOLY -> TONE_MELLOW;
            case ANXIOUS -> TONE_WARY;
            case RELIEVED -> TONE_CALM_HAPPY;
            case PEACEFUL -> getTone(primary == null ? secondary : primary);
        };
    }

    public static int getToneLevel(EmotionState emotion, double intensity) {
        double normalized = Math.max(0.0D, Math.min(1.0D, intensity));
        if (normalized < LEVEL_MID_THRESHOLD) {
            return 1;
        }
        if (normalized < LEVEL_HIGH_THRESHOLD) {
            return 2;
        }
        return 3;
    }

    public static String adjustToneForStyle(EmotionState emotion, SocialStyle style) {
        EmotionState resolvedEmotion = emotion == null ? EmotionState.CALM : emotion;
        SocialStyle resolvedStyle = style == null ? SocialStyle.ADAPTIVE : style;
        if (resolvedStyle == SocialStyle.PLAYFUL && resolvedEmotion == EmotionState.SAD) {
            return TONE_MELLOW;
        }
        if (resolvedStyle == SocialStyle.QUIET && resolvedEmotion == EmotionState.EXCITED) {
            return TONE_CALM_HAPPY;
        }
        if (resolvedStyle == SocialStyle.FAITHFUL && resolvedEmotion == EmotionState.ALERT) {
            return TONE_URGENT;
        }
        return getTone(resolvedEmotion);
    }
}
