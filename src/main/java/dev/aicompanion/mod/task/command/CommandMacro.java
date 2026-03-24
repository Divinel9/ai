package dev.aicompanion.mod.task.command;

import java.util.List;

public record CommandMacro(String name, List<String> commands) {
    public CommandMacro {
        name = name == null || name.isBlank() ? "macro" : name;
        commands = commands == null ? List.of() : List.copyOf(commands);
    }

    public List<String> expand() {
        return this.commands;
    }

    public String statusCode() {
        return "task:command:macro:name=" + this.name + ":count=" + this.commands.size();
    }
}
