package dev.aicompanion.mod.voice;

public interface TextToSpeechProvider {
    StreamingSpeechHandle synthesizeStreaming(VoiceReplyRequest request);
}
