package dev.aicompanion.mod.voice;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;

public final class VoiceEmotionModulator {
    private final EmotionVoiceModifier emotionVoiceModifier = new EmotionVoiceModifier();

    public ModulatedVoice modulate(VoiceReplyRequest request, EmotionState emotion, double intensity, SocialStyle style) {
        VoiceReplyRequest adjusted = this.emotionVoiceModifier.modify(request, emotion, intensity);
        adjusted = this.emotionVoiceModifier.adjustForStyle(adjusted, style);
        if (adjusted == null) {
            return new ModulatedVoice(null, 0.0D, 0.0D, 0.0D);
        }
        return new ModulatedVoice(adjusted, adjusted.suggestedSpeed(), adjusted.suggestedPitch(), adjusted.suggestedVolume());
    }

    public record ModulatedVoice(VoiceReplyRequest request, double speed, double pitch, double volume) {
    }
}
