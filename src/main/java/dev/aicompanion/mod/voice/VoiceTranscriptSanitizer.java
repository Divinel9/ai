package dev.aicompanion.mod.voice;

import java.util.Optional;

public final class VoiceTranscriptSanitizer {
    private VoiceTranscriptSanitizer() {
    }

    public static Optional<SpeechInput> sanitize(SpeechInput input) {
        if (input == null) {
            return Optional.empty();
        }

        String transcript = input.transcript() == null ? "" : input.transcript().trim();
        if (transcript.isBlank()) {
            return Optional.empty();
        }

        String locale = input.locale() == null || input.locale().isBlank() ? "ko-KR" : input.locale().trim();
        double confidence = Math.max(0.0D, Math.min(1.0D, input.confidence()));
        return Optional.of(new SpeechInput(transcript, locale, confidence));
    }
}
