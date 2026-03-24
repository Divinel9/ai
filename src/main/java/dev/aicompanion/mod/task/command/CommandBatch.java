package dev.aicompanion.mod.task.command;

import java.util.List;

public record CommandBatch(List<String> commands) {
    public CommandBatch {
        commands = commands == null ? List.of() : List.copyOf(commands);
    }

    public String statusCode() {
        return "task:command:batch:size=" + this.commands.size() + ":first=" + (this.commands.isEmpty() ? "none" : this.commands.get(0));
    }
}
