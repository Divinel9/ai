package dev.aicompanion.mod.dialogue;

import java.util.Optional;

public interface DialogueModelClient {
    Optional<DialogueIntent> interpret(DialogueContext context);
}
