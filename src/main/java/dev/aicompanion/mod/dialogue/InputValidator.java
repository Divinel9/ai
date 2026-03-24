package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.AiCompanionMod;
import java.util.Optional;
import java.util.UUID;

/**
 * Unified input validation gate that combines length enforcement, HTML/script stripping,
 * prompt injection detection, and per-player rate limiting.
 *
 * <p>Usage: call {@link #validate(UUID, String)} at the start of message handling.
 * Returns a {@link Result} indicating whether the input was accepted (with sanitized text)
 * or rejected (with a reason string).</p>
 */
public final class InputValidator {

    private InputValidator() {
    }

    /**
     * Validates and sanitizes player input.
     *
     * @param playerId the UUID of the player sending the message
     * @param rawInput the raw player input
     * @return a Result containing either sanitized text or a rejection reason
     */
    public static Result validate(UUID playerId, String rawInput) {
        // Null / blank check
        if (rawInput == null || rawInput.isBlank()) {
            return Result.rejected("empty_input");
        }

        // 1. Length check (before sanitization, to catch oversized payloads early)
        Optional<String> lengthRejection = MessageLengthEnforcer.check(rawInput);
        if (lengthRejection.isPresent()) {
            AiCompanionMod.LOGGER.warn("InputValidator: rejected input from {} - {}", playerId, lengthRejection.get());
            return Result.rejected(lengthRejection.get());
        }

        // 2. Sanitize HTML/script tags and control characters
        String sanitized = InputSanitizer.sanitize(rawInput);
        if (sanitized.isBlank()) {
            return Result.rejected("empty_after_sanitization");
        }

        // 3. Prompt injection detection
        Optional<String> injectionRejection = PromptInjectionDetector.detect(sanitized);
        if (injectionRejection.isPresent()) {
            AiCompanionMod.LOGGER.warn("InputValidator: rejected input from {} - {}", playerId, injectionRejection.get());
            return Result.rejected(injectionRejection.get());
        }

        // 4. Rate limiting
        Optional<String> rateRejection = RateLimiter.check(playerId);
        if (rateRejection.isPresent()) {
            AiCompanionMod.LOGGER.warn("InputValidator: rejected input from {} - {}", playerId, rateRejection.get());
            return Result.rejected(rateRejection.get());
        }

        return Result.accepted(sanitized);
    }

    /**
     * Result of input validation.
     */
    public static final class Result {
        private final boolean accepted;
        private final String sanitizedText;
        private final String rejectionReason;

        private Result(boolean accepted, String sanitizedText, String rejectionReason) {
            this.accepted = accepted;
            this.sanitizedText = sanitizedText;
            this.rejectionReason = rejectionReason;
        }

        static Result accepted(String sanitizedText) {
            return new Result(true, sanitizedText, null);
        }

        static Result rejected(String reason) {
            return new Result(false, null, reason);
        }

        public boolean isAccepted() {
            return this.accepted;
        }

        public String sanitizedText() {
            return this.sanitizedText;
        }

        public String rejectionReason() {
            return this.rejectionReason;
        }
    }
}
