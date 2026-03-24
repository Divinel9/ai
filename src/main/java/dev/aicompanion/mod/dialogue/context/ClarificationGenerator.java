package dev.aicompanion.mod.dialogue.context;

import dev.aicompanion.mod.dialogue.RegistryLexicon;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

public final class ClarificationGenerator {
    public static final double CLARIFICATION_THRESHOLD = 0.5D;
    static final String CLARIFY_CODE = "nlu.clarify";
    static final int MAX_INTERPRETATIONS = 3;
    static final double MATCH_THRESHOLD = 0.5D;

    public Optional<String> generate(String input, double confidence) {
        if (input == null || input.isBlank() || confidence >= CLARIFICATION_THRESHOLD) {
            return Optional.empty();
        }
        return Optional.of(buildClarificationCode(input, confidence));
    }

    public String buildClarificationCode(String input, double confidence) {
        return "dialogue:clarify:input="
            + sanitize(input)
            + ":confidence="
            + String.format(Locale.ROOT, "%.2f", confidence);
    }

    public String generateClarification(String ambiguousCommand, List<String> possibleInterpretations) {
        String interpretations = possibleInterpretations == null
            ? ""
            : possibleInterpretations.stream().limit(MAX_INTERPRETATIONS).map(this::sanitize).reduce((left, right) -> left + "," + right).orElse("");
        return CLARIFY_CODE + ":command=" + sanitize(ambiguousCommand == null ? "" : ambiguousCommand) + ":options=" + interpretations;
    }

    public Optional<String> matchClarificationResponse(String response, List<String> interpretations) {
        if (response == null || response.isBlank() || interpretations == null || interpretations.isEmpty()) {
            return Optional.empty();
        }
        String normalized = response.toLowerCase(Locale.ROOT);
        if (RegistryLexicon.matchesClarificationFirst(normalized) || normalized.equals("1")) {
            return Optional.of(interpretations.get(0));
        }
        if ((RegistryLexicon.matchesClarificationSecond(normalized) || normalized.equals("2")) && interpretations.size() >= 2) {
            return Optional.of(interpretations.get(1));
        }
        return interpretations.stream()
            .filter(option -> option != null && !option.isBlank())
            .filter(option -> similarity(normalized, option.toLowerCase(Locale.ROOT)) >= MATCH_THRESHOLD)
            .findFirst();
    }

    private String sanitize(String input) {
        return input.replace(':', '_').replace(' ', '_');
    }

    private double similarity(String left, String right) {
        if (left.equals(right)) {
            return 1.0D;
        }
        if (left.isBlank() || right.isBlank()) {
            return 0.0D;
        }
        int common = 0;
        int length = Math.min(left.length(), right.length());
        for (int i = 0; i < length; i++) {
            if (left.charAt(i) == right.charAt(i)) {
                common++;
            }
        }
        return common / (double) Math.max(left.length(), right.length());
    }
}
