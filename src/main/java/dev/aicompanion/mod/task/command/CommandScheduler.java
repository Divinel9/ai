package dev.aicompanion.mod.task.command;

import java.util.List;

public final class CommandScheduler {
    public ScheduledCommand schedule(String command, long executeAtTick) {
        return new ScheduledCommand(command == null ? "" : command, Math.max(0L, executeAtTick));
    }

    public List<ScheduledCommand> due(List<ScheduledCommand> commands, long currentTick) {
        return commands == null ? List.of() : commands.stream().filter(command -> command.executeAtTick() <= currentTick).toList();
    }

    public record ScheduledCommand(String command, long executeAtTick) {
        public String statusCode() {
            return "task:command:scheduler:command=" + this.command + ":tick=" + this.executeAtTick;
        }
    }
}
