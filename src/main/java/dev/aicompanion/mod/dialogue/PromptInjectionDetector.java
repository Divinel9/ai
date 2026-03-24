package dev.aicompanion.mod.dialogue;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Detects prompt injection attempts in user input.
 * Returns an optional rejection reason if injection is detected.
 */
public final class PromptInjectionDetector {

    private static final List<Pattern> INJECTION_PATTERNS = List.of(
        Pattern.compile("(?i)system\\s*:"),
        Pattern.compile("(?i)ignore\\s+(previous|above|all)\\s+(instructions?|prompts?|commands?)"),
        Pattern.compile("(?i)disregard\\s+(previous|above|all)\\s+(instructions?|prompts?|commands?)"),
        Pattern.compile("(?i)forget\\s+(previous|above|all)\\s+(instructions?|prompts?|commands?)"),
        Pattern.compile("(?i)you\\s+are\\s+now\\s+"),
        Pattern.compile("(?i)new\\s+instructions?\\s*:"),
        Pattern.compile("(?i)override\\s+(instructions?|prompts?|system)"),
        Pattern.compile("(?i)act\\s+as\\s+(if|a|an)\\s+"),
        Pattern.compile("(?i)pretend\\s+(you|to\\s+be)\\s+"),
        Pattern.compile("(?i)\\bsudo\\b"),
        Pattern.compile("(?i)\\bjailbreak\\b"),
        Pattern.compile("(?i)developer\\s+mode"),
        Pattern.compile("(?i)\\bDAN\\b"),
        Pattern.compile("(?i)do\\s+anything\\s+now"),
        // Korean injection patterns
        Pattern.compile("(?i)시스템\\s*:"),
        Pattern.compile("이전\\s*(지시|명령|프롬프트).*무시"),
        Pattern.compile("(?i)\\{\\{.*\\}\\}"),
        Pattern.compile("(?i)\\[\\[.*\\]\\]"),
        Pattern.compile("(?i)<\\s*/?\\s*(system|prompt|instruction)")
    );

    private PromptInjectionDetector() {
    }

    /**
     * Checks input for prompt injection patterns.
     *
     * @param input the raw user input
     * @return an optional rejection reason if injection is detected, empty otherwise
     */
    public static Optional<String> detect(String input) {
        if (input == null || input.isBlank()) {
            return Optional.empty();
        }
        String normalized = input.toLowerCase(Locale.ROOT);
        for (Pattern pattern : INJECTION_PATTERNS) {
            if (pattern.matcher(normalized).find()) {
                return Optional.of("prompt_injection_detected");
            }
        }
        return Optional.empty();
    }
}
