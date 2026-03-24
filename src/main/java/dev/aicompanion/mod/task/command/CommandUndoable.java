package dev.aicompanion.mod.task.command;

public record CommandUndoable(String commandId, String undoAction, boolean supported) {
    public CommandUndoable {
        commandId = commandId == null || commandId.isBlank() ? "none" : commandId;
        undoAction = undoAction == null || undoAction.isBlank() ? "none" : undoAction;
    }

    public String statusCode() {
        return "task:command:undoable:id=" + this.commandId + ":undo=" + this.undoAction + ":supported=" + this.supported;
    }
}
