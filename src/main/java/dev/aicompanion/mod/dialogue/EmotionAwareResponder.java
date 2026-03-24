package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.emotion.EmotionState;

public final class EmotionAwareResponder {
    public EmotionResponse respond(String base, EmotionState emotion, boolean urgent) {
        EmotionState resolved = emotion == null ? EmotionState.CALM : emotion;
        String prefix = urgent ? "urgent|" : "steady|";
        return new EmotionResponse(prefix + "emotion:" + resolved.name().toLowerCase(java.util.Locale.ROOT) + "|" + (base == null ? "" : base.trim()), resolved);
    }

    public record EmotionResponse(String response, EmotionState emotion) {
    }
}
