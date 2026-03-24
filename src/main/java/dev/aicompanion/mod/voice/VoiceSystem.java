package dev.aicompanion.mod.voice;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Optional;
import net.minecraft.server.network.ServerPlayerEntity;

public interface VoiceSystem {
    SpeechToTextProvider speechToText();

    TextToSpeechProvider textToSpeech();

    VoicePlaybackAdapter playbackAdapter();

    Optional<SpeechInput> acceptPlayerAudio(ServerPlayerEntity player, byte[] rawAudioPcm);

    boolean acceptTranscript(ServerPlayerEntity player, SpeechInput input);

    void queueReply(CompanionEntity companion, ServerPlayerEntity player, String text, boolean lowLatencyPreferred);

    default void queueReply(
        CompanionEntity companion,
        ServerPlayerEntity player,
        String text,
        boolean lowLatencyPreferred,
        VoiceEmotionTone emotionTone,
        EmotionState emotionState
    ) {
        queueReply(companion, player, text, lowLatencyPreferred);
    }
}
