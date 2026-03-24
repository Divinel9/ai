package dev.aicompanion.mod.voice;

public interface TextToSpeechProvider {
    StreamingSpeechHandle synthesizeStreaming(VoiceReplyRequest request);

    default boolean supportsLowLatency() {
        return true;
    }
}
