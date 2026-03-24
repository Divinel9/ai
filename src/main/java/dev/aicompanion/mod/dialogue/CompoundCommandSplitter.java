package dev.aicompanion.mod.dialogue;

import java.util.ArrayList;
import java.util.List;

public final class CompoundCommandSplitter {
    static final String COMPOUND_SEPARATORS_CODE = "nlu.separators";
    static final int MAX_COMPOUND_COMMANDS = 5;
    static final String ORDER_SEQUENTIAL = "order.sequential";
    static final String ORDER_PARALLEL = "order.parallel";

    private CompoundCommandSplitter() {
    }

    public static List<String> split(String text) {
        String normalized = text == null ? "" : text.trim();
        if (normalized.isBlank()) return List.of();
        String working = normalized;
        for (String delimiter : RegistryLexicon.getCompoundDelimiters()) {
            working = working.replace(delimiter, "\u0000");
        }
        String[] parts = working.split("\u0000");
        List<String> result = new ArrayList<>();
        for (String part : parts) {
            String trimmed = part.trim();
            if (!trimmed.isBlank()) {
                result.add(trimmed);
            }
        }
        return result.isEmpty() ? List.of(normalized) : List.copyOf(result);
    }

    public static List<String> splitCommands(String playerMessage) {
        List<String> commands = split(playerMessage);
        return commands.size() > MAX_COMPOUND_COMMANDS ? List.copyOf(commands.subList(0, MAX_COMPOUND_COMMANDS)) : commands;
    }

    public static String determineExecutionOrder(List<String> commands) {
        if (commands == null || commands.size() <= 1) {
            return ORDER_SEQUENTIAL;
        }
        boolean parallel = commands.stream().filter(command -> command != null).anyMatch(command -> RegistryLexicon.matchesParallelExecution(command));
        return parallel ? ORDER_PARALLEL : ORDER_SEQUENTIAL;
    }
}
