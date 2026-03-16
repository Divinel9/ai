package dev.aicompanion.mod.dialogue;

import java.util.Optional;

public final class NoOpDialogueModelClient implements DialogueModelClient {
    @Override
    public Optional<DialogueIntent> interpret(DialogueContext context) {
        return Optional.empty();
    }
}
