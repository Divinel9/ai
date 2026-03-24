package dev.aicompanion.mod.dialogue;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

public final class ConversationContextResolver {
    static final String[] REFERENCE_PATTERNS = {"아까", "그거", "이전에", "방금", "전에 말한"};

    private ConversationContextResolver() {
    }

    public static boolean hasReference(String input) {
        String normalized = input == null ? "" : input.toLowerCase(Locale.ROOT);
        for (String pattern : REFERENCE_PATTERNS) {
            if (normalized.contains(pattern.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    public static Optional<String> resolveReference(String input, List<PlayerConversationHistory.ConversationTurn> history) {
        if (!hasReference(input) || history == null || history.isEmpty()) {
            return Optional.empty();
        }
        return history.stream()
            .sorted((left, right) -> Long.compare(right.gameTick(), left.gameTick()))
            .map(PlayerConversationHistory.ConversationTurn::playerMessage)
            .filter(message -> message != null && !message.isBlank())
            .findFirst();
    }
}
