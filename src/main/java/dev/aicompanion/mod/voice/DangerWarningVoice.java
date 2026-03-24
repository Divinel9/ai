package dev.aicompanion.mod.voice;

import dev.aicompanion.mod.ai.emotion.EmotionState;

public final class DangerWarningVoice {
    public String onAfraid(String trigger) {
        String safeTrigger = trigger == null || trigger.isBlank() ? "unknown" : trigger;
        return "voice:danger_warning:trigger=" + safeTrigger;
    }

    public boolean shouldWarn(EmotionState newState) {
        return newState == EmotionState.AFRAID;
    }

    public String composeWarning(String dangerType, boolean urgent) {
        String normalizedType = dangerType == null || dangerType.isBlank() ? "unknown" : dangerType;
        return urgent
            ? "voice:danger_warning:urgent=" + normalizedType
            : "voice:danger_warning:type=" + normalizedType;
    }
}
