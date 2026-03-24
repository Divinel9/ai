package dev.aicompanion.mod.dialogue;

import java.util.List;
import java.util.Locale;

public final class CommandCompletionSuggester {
    static final int MAX_SUGGESTIONS = 3;
    static final double COMPLETION_CONFIDENCE_MIN = 0.4D;

    public List<String> suggestCompletion(String partialCommand, List<String> recentCommands) {
        if (partialCommand == null || partialCommand.isBlank() || recentCommands == null || recentCommands.isEmpty()) {
            return List.of();
        }
        String normalized = partialCommand.toLowerCase(Locale.ROOT);
        return recentCommands.stream()
            .filter(command -> command != null && !command.isBlank())
            .filter(command -> command.toLowerCase(Locale.ROOT).startsWith(normalized) || command.toLowerCase(Locale.ROOT).contains(normalized))
            .distinct()
            .limit(MAX_SUGGESTIONS)
            .toList();
    }
}
