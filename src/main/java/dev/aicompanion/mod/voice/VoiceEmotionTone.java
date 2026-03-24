package dev.aicompanion.mod.voice;

public enum VoiceEmotionTone {
    CALM("Speak with a calm, steady tone."),
    URGENT("Speak urgently and briefly."),
    CHEERFUL("Speak with an upbeat, friendly tone."),
    WORRIED("Speak with a concerned, careful tone."),
    TIRED("Speak slowly and with less energy."),
    SAD("Speak softly with a somber tone."),
    EXCITED("Speak with high energy and excitement.");

    private final String instructionSuffix;

    VoiceEmotionTone(String instructionSuffix) {
        this.instructionSuffix = instructionSuffix;
    }

    public String instructionSuffix() {
        return this.instructionSuffix;
    }

    public static VoiceEmotionTone fromUrgency(boolean urgent, boolean cheerful) {
        if (urgent) {
            return URGENT;
        }
        if (cheerful) {
            return CHEERFUL;
        }
        return CALM;
    }
}
