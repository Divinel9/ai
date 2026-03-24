package dev.aicompanion.mod.task.command;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

public final class CommandQueue {
    private final Deque<CommandParser.ParsedCommand> commands = new ArrayDeque<>();

    public void enqueue(CommandParser.ParsedCommand command) {
        if (command != null) {
            this.commands.addLast(command);
        }
    }

    public CommandParser.ParsedCommand poll() {
        return this.commands.pollFirst();
    }

    public List<CommandParser.ParsedCommand> snapshot() {
        return List.copyOf(this.commands);
    }

    public String statusCode() {
        return "task:command:queue:size=" + this.commands.size() + ":head=" + (this.commands.peekFirst() == null ? "none" : this.commands.peekFirst().verb());
    }
}
