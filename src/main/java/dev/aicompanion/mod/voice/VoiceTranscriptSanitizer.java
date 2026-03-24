package dev.aicompanion.mod.voice;

import java.util.Optional;

public final class VoiceTranscriptSanitizer {
    private static final String DEFAULT_LOCALE = "ko-KR";

    private VoiceTranscriptSanitizer() {
    }

    public static Optional<SpeechInput> sanitize(SpeechInput input, VoiceRuntimeConfig config) {
        if (input == null) {
            return Optional.empty();
        }
        double minConfidence = config != null ? config.sttMinConfidence() : 0.0D;
        if (minConfidence > 0.0D && input.confidence() > 0.0D && input.confidence() < minConfidence) {
            return Optional.empty();
        }
        return sanitize(input);
    }

    public static Optional<SpeechInput> sanitize(SpeechInput input) {
        if (input == null) {
            return Optional.empty();
        }

        SpeechInput processed = normalizeInput(input);
        String transcript = processed.transcript() == null ? "" : processed.transcript().trim();
        if (transcript.isBlank()) {
            return Optional.empty();
        }

        String locale = processed.locale() == null || processed.locale().isBlank() ? DEFAULT_LOCALE : processed.locale().trim();
        double confidence = Math.max(0.0D, Math.min(1.0D, processed.confidence()));
        return Optional.of(new SpeechInput(transcript, locale, confidence));
    }

    private static SpeechInput normalizeInput(SpeechInput input) {
        SpeechInput processed = VoiceTranscriptPostProcessor.process(input);
        if (processed == null) {
            return new SpeechInput("", DEFAULT_LOCALE, 0.0D);
        }
        String corrected = SttPostProcessor.correctMinecraftTerms(processed.transcript());
        return new SpeechInput(corrected, processed.locale(), processed.confidence());
    }
}
