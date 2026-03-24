package dev.aicompanion.mod.dialogue.context;

import dev.aicompanion.mod.dialogue.RegistryLexicon;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

public final class ConversationReferenceResolver {
    public static final int REFERENCE_WINDOW = 5;
    public static final Set<String> PRONOUNS = RegistryLexicon.getConversationPronouns();
    static final String PRONOUN_THIS = RegistryLexicon.getPronounThis();
    static final String PRONOUN_THAT = RegistryLexicon.getPronounThat();
    static final String PRONOUN_IT = RegistryLexicon.getPronounIt();
    static final int MAX_CONTEXT_LOOKBACK = 5;
    static final double REFERENT_CONFIDENCE_THRESHOLD = 0.6D;
    private static final double TARGET_REFERENT_CONFIDENCE = 0.8D;
    private static final double ACTION_REFERENT_CONFIDENCE = 0.6D;

    public Optional<String> resolve(String input, List<String> recentContext) {
        if (!containsReference(input) || recentContext == null || recentContext.isEmpty()) {
            return Optional.empty();
        }
        return recentContext.stream()
            .filter(context -> context != null && !context.isBlank())
            .skip(Math.max(0, recentContext.size() - REFERENCE_WINDOW))
            .reduce((first, second) -> second);
    }

    public boolean containsReference(String input) {
        if (input == null || input.isBlank()) {
            return false;
        }
        String normalized = input.toLowerCase(Locale.ROOT);
        return PRONOUNS.stream().anyMatch(normalized::contains);
    }

    public Optional<String> resolvePronoun(String pronoun, List<String> recentContext) {
        if (pronoun == null || pronoun.isBlank() || recentContext == null || recentContext.isEmpty()) {
            return Optional.empty();
        }
        String normalizedPronoun = pronoun.trim().toLowerCase(Locale.ROOT);
        if (!(normalizedPronoun.contains(PRONOUN_THIS) || normalizedPronoun.contains(PRONOUN_THAT) || normalizedPronoun.contains(PRONOUN_IT))) {
            return Optional.empty();
        }
        int start = Math.max(0, recentContext.size() - MAX_CONTEXT_LOOKBACK);
        return recentContext.subList(start, recentContext.size()).stream()
            .filter(context -> context != null && !context.isBlank())
            .reduce((left, right) -> right);
    }

    public Optional<String> inferReferent(String pronoun, String lastAction, String lastTarget) {
        String normalizedPronoun = pronoun == null ? "" : pronoun.trim().toLowerCase(Locale.ROOT);
        if (normalizedPronoun.isBlank()) {
            return Optional.empty();
        }
        if (normalizedPronoun.contains(PRONOUN_THIS) || normalizedPronoun.contains(PRONOUN_THAT) || normalizedPronoun.contains(PRONOUN_IT)) {
            if (lastTarget != null && !lastTarget.isBlank() && TARGET_REFERENT_CONFIDENCE >= REFERENT_CONFIDENCE_THRESHOLD) {
                return Optional.of(lastTarget);
            }
            if (lastAction != null && !lastAction.isBlank() && ACTION_REFERENT_CONFIDENCE >= REFERENT_CONFIDENCE_THRESHOLD) {
                return Optional.of(lastAction);
            }
        }
        return Optional.empty();
    }
}
