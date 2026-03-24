package dev.aicompanion.mod.dialogue;

public interface DialogueInterpreter {
    DialogueIntent interpret(DialogueContext context);

    default java.util.Optional<DialogueIntent> interpretOptional(DialogueContext context) {
        return java.util.Optional.ofNullable(interpret(context));
    }
}
