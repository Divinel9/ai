package dev.aicompanion.mod.dialogue.context;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class QueryCommandSplitter {
    private static final Set<String> QUERY_MARKERS = Set.of("?", "어디", "뭐", "얼마나");
    private static final Set<String> COMMAND_MARKERS = Set.of("해줘", "해봐", "가자", "찾아줘", "캐줘");

    public SplitResult split(String input) {
        if (input == null || input.isBlank()) {
            return new SplitResult(List.of(), List.of());
        }
        List<String> queries = new ArrayList<>();
        List<String> commands = new ArrayList<>();
        for (String sentence : input.split("(?<=[?!.])\\s+")) {
            String normalized = sentence.trim();
            if (normalized.isBlank()) {
                continue;
            }
            if (isQuery(normalized)) {
                queries.add(normalized);
            }
            if (isCommand(normalized)) {
                commands.add(normalized);
            }
        }
        if (queries.isEmpty() && commands.isEmpty()) {
            if (isQuery(input)) {
                queries.add(input.trim());
            } else if (isCommand(input)) {
                commands.add(input.trim());
            }
        }
        return new SplitResult(List.copyOf(queries), List.copyOf(commands));
    }

    public boolean isQuery(String sentence) {
        if (sentence == null || sentence.isBlank()) {
            return false;
        }
        return QUERY_MARKERS.stream().anyMatch(sentence::contains);
    }

    public boolean isCommand(String sentence) {
        if (sentence == null || sentence.isBlank()) {
            return false;
        }
        return COMMAND_MARKERS.stream().anyMatch(sentence::contains);
    }

    public record SplitResult(List<String> queries, List<String> commands) {
    }
}
