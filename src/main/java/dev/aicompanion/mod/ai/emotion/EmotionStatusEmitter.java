package dev.aicompanion.mod.ai.emotion;

import java.util.Locale;

public final class EmotionStatusEmitter {
    static final String STATUS_PREFIX = "emotion:changed:";
    static final String SPEAK_PREFIX = "emotion:speak:";
    static final String STATUS_EMOTION_CHANGE = "emotion.change";
    static final String STATUS_COMPOUND_ACTIVE = "emotion.compound";

    public String emitTransition(EmotionState from, EmotionState to) {
        return emitChange(from, to);
    }

    public String emitChange(EmotionState from, EmotionState to) {
        return STATUS_PREFIX + normalize(from) + "_to_" + normalize(to);
    }

    public String emitCurrent(EmotionState state) {
        return "emotion:current=" + normalize(state);
    }

    public String emitExpired(EmotionState state) {
        return "emotion:expired:" + normalize(state) + "_to_calm";
    }

    public String emitSpeakTrigger(EmotionState state) {
        return SPEAK_PREFIX + normalize(state);
    }

    public String getNameplateEmotionCode(EmotionState emotion) {
        return "emotion.nameplate." + normalize(emotion);
    }

    public String getNameplateColor(EmotionState emotion) {
        return switch (emotion == null ? EmotionState.CALM : emotion) {
            case HAPPY -> "GREEN";
            case SAD -> "GRAY";
            case AFRAID -> "RED";
            case ALERT -> "YELLOW";
            case CALM -> "WHITE";
            case EXCITED -> "AQUA";
            case TIRED, BORED -> "DARK_GRAY";
        };
    }

    public String emitEmotionStatusCode(EmotionState emotion, CompoundEmotionState.CompoundEmotion compound) {
        if (compound != null) {
            return STATUS_COMPOUND_ACTIVE + ":" + compound.name().toLowerCase();
        }
        return STATUS_EMOTION_CHANGE + ":" + normalize(emotion);
    }

    private String normalize(EmotionState state) {
        return (state == null ? EmotionState.CALM : state).name().toLowerCase(Locale.ROOT);
    }
}
