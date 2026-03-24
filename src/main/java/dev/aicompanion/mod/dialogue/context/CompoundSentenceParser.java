package dev.aicompanion.mod.dialogue.context;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class CompoundSentenceParser {
    public static final int MAX_COMMANDS = 5;
    public static final Set<String> DELIMITERS = Set.of("그리고", "하고", "다음에", ",");
    private static final String CONJUNCTION_SUFFIX = "고 ";

    public List<String> parse(String input) {
        if (input == null || input.isBlank()) {
            return List.of();
        }
        List<String> commands = new ArrayList<>(List.of(input));
        for (String delimiter : DELIMITERS) {
            List<String> next = new ArrayList<>();
            for (String command : commands) {
                next.addAll(List.of(command.split(java.util.regex.Pattern.quote(delimiter))));
            }
            commands = next;
        }
        commands = commands.stream()
            .flatMap(command -> List.of(command.split(java.util.regex.Pattern.quote(CONJUNCTION_SUFFIX))).stream())
            .toList();
        return commands.stream()
            .map(this::normalize)
            .filter(command -> !command.isBlank())
            .limit(MAX_COMMANDS)
            .toList();
    }

    public String normalize(String command) {
        return command == null ? "" : command.trim();
    }
}
