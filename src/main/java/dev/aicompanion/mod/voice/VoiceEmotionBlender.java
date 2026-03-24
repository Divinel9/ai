package dev.aicompanion.mod.voice;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import java.util.Locale;

public final class VoiceEmotionBlender {
    public BlendedEmotion blend(EmotionState primary, EmotionState secondary, double weight) {
        EmotionState main = primary == null ? EmotionState.CALM : primary;
        EmotionState support = secondary == null ? EmotionState.CALM : secondary;
        double clampedWeight = Math.max(0.0D, Math.min(1.0D, weight));
        double speed = mix(VoiceEmotionToneMapper.mapSpeed(main), VoiceEmotionToneMapper.mapSpeed(support), clampedWeight);
        double pitch = mix(VoiceEmotionToneMapper.mapPitch(main), VoiceEmotionToneMapper.mapPitch(support), clampedWeight);
        double volume = mix(VoiceEmotionToneMapper.mapVolume(main), VoiceEmotionToneMapper.mapVolume(support), clampedWeight);
        String label = main.name().toLowerCase(Locale.ROOT) + "+" + support.name().toLowerCase(Locale.ROOT);
        return new BlendedEmotion(label, speed, pitch, volume);
    }

    private double mix(double primary, double secondary, double weight) {
        return (primary * (1.0D - weight)) + (secondary * weight);
    }

    public record BlendedEmotion(String label, double speed, double pitch, double volume) {
    }
}
