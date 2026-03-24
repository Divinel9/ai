package dev.aicompanion.mod.task.command;

import java.util.Arrays;
import java.util.List;

public final class CommandParser {
    public ParsedCommand parse(String raw) {
        String safe = raw == null ? "" : raw.trim();
        if (safe.isBlank()) {
            return new ParsedCommand("none", List.of(), false);
        }
        List<String> tokens = Arrays.stream(safe.split("\\s+")).toList();
        return new ParsedCommand(tokens.get(0).toLowerCase(java.util.Locale.ROOT), tokens.stream().skip(1).toList(), true);
    }

    public record ParsedCommand(String verb, List<String> arguments, boolean valid) {
        public ParsedCommand {
            verb = verb == null || verb.isBlank() ? "none" : verb;
            arguments = arguments == null ? List.of() : List.copyOf(arguments);
        }

        public String statusCode() {
            return "task:command:parsed:verb=" + this.verb + ":args=" + this.arguments.size() + ":valid=" + this.valid;
        }
    }
}
