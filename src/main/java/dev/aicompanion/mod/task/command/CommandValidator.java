package dev.aicompanion.mod.task.command;

import java.util.Set;

public final class CommandValidator {
    public ValidationResult validate(CommandParser.ParsedCommand command, Set<String> allowedVerbs) {
        boolean allowed = command != null && command.valid() && allowedVerbs != null && allowedVerbs.contains(command.verb());
        return new ValidationResult(allowed, command == null ? "none" : command.verb(), allowed ? "ok" : "unsupported");
    }

    public record ValidationResult(boolean valid, String verb, String reason) {
        public String statusCode() {
            return "task:command:validation:valid=" + this.valid + ":verb=" + this.verb + ":reason=" + this.reason;
        }
    }
}
