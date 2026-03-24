package dev.aicompanion.mod.ai.emotion;

public final class EmotionDecayManager {
    public DecayResult decay(EmotionState emotion, float intensity, long elapsedTicks) {
        EmotionState resolved = emotion == null ? EmotionState.CALM : emotion;
        float currentIntensity = Math.max(0.0F, Math.min(1.0F, intensity));
        float decayRate = resolved == EmotionState.CALM ? 0.0F : Math.max(0.02F, elapsedTicks / 2400.0F);
        float nextIntensity = Math.max(0.0F, currentIntensity - decayRate);
        EmotionState nextEmotion = nextIntensity <= 0.05F ? EmotionState.CALM : resolved;
        return new DecayResult(nextEmotion, nextIntensity, decayRate);
    }

    public record DecayResult(EmotionState nextEmotion, float nextIntensity, float decayRate) {
    }
}
