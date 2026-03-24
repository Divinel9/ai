package dev.aicompanion.mod.voice;

import java.util.Optional;

public interface SpeechToTextProvider {
    Optional<SpeechInput> transcribe(byte[] rawAudioPcm);

    default Optional<SpeechInput> transcribe(byte[] rawAudioPcm, String localeHint) {
        return transcribe(rawAudioPcm).map(input -> new SpeechInput(
            input.transcript(),
            localeHint == null || localeHint.isBlank() ? input.locale() : localeHint,
            input.confidence()
        ));
    }
}
