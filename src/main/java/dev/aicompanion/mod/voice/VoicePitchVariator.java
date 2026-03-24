package dev.aicompanion.mod.voice;

import dev.aicompanion.mod.ai.emotion.EmotionState;

public final class VoicePitchVariator {
    public PitchPlan vary(EmotionState emotion, double randomness) {
        double base = VoiceEmotionToneMapper.mapPitch(emotion);
        double pitch = Math.max(0.75D, Math.min(1.35D, base + randomness));
        return new PitchPlan(pitch, randomness);
    }

    public record PitchPlan(double pitch, double randomness) {
    }
}
