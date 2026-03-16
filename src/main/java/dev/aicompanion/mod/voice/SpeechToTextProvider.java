package dev.aicompanion.mod.voice;

import java.util.Optional;

public interface SpeechToTextProvider {
    Optional<SpeechInput> transcribe(byte[] rawAudioPcm);
}
