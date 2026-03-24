package dev.aicompanion.mod.voice;

import dev.aicompanion.mod.ai.emotion.EmotionState;

public final class TtsEmotionTone {
    private static final double DEFAULT_SPEED = 1.0D;
    private static final int DEFAULT_MAX_CHARS = 72;
    static final double HAPPY_SPEED = 1.3D;
    static final String HAPPY_VOICE = "alloy";
    static final double SAD_SPEED = 1.0D;
    static final String SAD_VOICE = "alloy";
    static final double ALERT_SPEED = 1.5D;
    static final int ALERT_MAX_CHARS = 20;
    static final double TIRED_SPEED = 0.9D;
    static final double AFRAID_SPEED = 1.4D;
    static final boolean AFRAID_TREMOLO = true;
    static final double EXCITED_SPEED = 1.3D;
    static final boolean EXCITED_PITCH_HIGH = true;
    static final double BORED_SPEED = 0.8D;
    static final boolean BORED_PITCH_LOW = true;

    public TtsConfig getTtsConfig(EmotionState state) {
        EmotionState resolved = state == null ? EmotionState.CALM : state;
        return switch (resolved) {
            case HAPPY -> new TtsConfig(HAPPY_SPEED, HAPPY_VOICE, DEFAULT_MAX_CHARS, false, false, false);
            case SAD -> new TtsConfig(SAD_SPEED, SAD_VOICE, DEFAULT_MAX_CHARS, false, false, false);
            case ALERT -> new TtsConfig(ALERT_SPEED, "alloy", ALERT_MAX_CHARS, false, false, false);
            case TIRED -> new TtsConfig(TIRED_SPEED, "alloy", DEFAULT_MAX_CHARS, false, false, false);
            case AFRAID -> new TtsConfig(AFRAID_SPEED, "alloy", DEFAULT_MAX_CHARS, AFRAID_TREMOLO, false, false);
            case EXCITED -> new TtsConfig(EXCITED_SPEED, "alloy", DEFAULT_MAX_CHARS, false, EXCITED_PITCH_HIGH, false);
            case BORED -> new TtsConfig(BORED_SPEED, "alloy", DEFAULT_MAX_CHARS, false, false, BORED_PITCH_LOW);
            default -> new TtsConfig(DEFAULT_SPEED, "alloy", DEFAULT_MAX_CHARS, false, false, false);
        };
    }

    public record TtsConfig(
        double speed,
        String voice,
        int maxChars,
        boolean tremolo,
        boolean highPitch,
        boolean lowPitch
    ) {
    }
}
