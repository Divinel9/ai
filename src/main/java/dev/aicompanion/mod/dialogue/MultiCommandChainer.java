package dev.aicompanion.mod.dialogue;

import java.util.List;

public final class MultiCommandChainer {
    public CommandChain chain(List<String> commands, boolean strictOrder) {
        List<String> filtered = commands == null ? List.of() : commands.stream()
            .filter(command -> command != null && !command.isBlank())
            .map(String::trim)
            .toList();
        String joined = strictOrder ? String.join(" -> ", filtered) : String.join(" | ", filtered);
        return new CommandChain(filtered, joined, strictOrder);
    }

    public record CommandChain(List<String> commands, String joined, boolean strictOrder) {
    }
}
