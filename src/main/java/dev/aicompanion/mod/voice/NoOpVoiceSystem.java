package dev.aicompanion.mod.voice;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Optional;
import net.minecraft.server.network.ServerPlayerEntity;

public final class NoOpVoiceSystem implements VoiceSystem {
    private static final SpeechToTextProvider NO_OP_STT = rawAudioPcm -> Optional.empty();
    private static final TextToSpeechProvider NO_OP_TTS = request -> new StreamingSpeechHandle() {
        @Override
        public boolean isStreaming() {
            return false;
        }

        @Override
        public void cancel() {
        }
    };
    private static final VoicePlaybackAdapter NO_OP_PLAYBACK = (companion, handle) -> {
    };

    @Override
    public SpeechToTextProvider speechToText() {
        return NO_OP_STT;
    }

    @Override
    public TextToSpeechProvider textToSpeech() {
        return NO_OP_TTS;
    }

    @Override
    public VoicePlaybackAdapter playbackAdapter() {
        return NO_OP_PLAYBACK;
    }

    @Override
    public Optional<SpeechInput> acceptPlayerAudio(ServerPlayerEntity player, byte[] rawAudioPcm) {
        return Optional.empty();
    }

    @Override
    public boolean acceptTranscript(ServerPlayerEntity player, SpeechInput input) {
        return false;
    }

    @Override
    public void queueReply(CompanionEntity companion, ServerPlayerEntity player, String text, boolean lowLatencyPreferred) {
        AiCompanionMod.LOGGER.debug("Voice scaffold received reply for {} (lowLatencyPreferred={}): {}", player.getName().getString(), lowLatencyPreferred, text);
    }
}