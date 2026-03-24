package dev.aicompanion.mod.dialogue;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

public interface DialogueModelClient {
    Optional<DialogueIntent> interpret(DialogueContext context);

    default Optional<PreparedDialogueRequest> prepare(DialogueContext context) {
        return Optional.empty();
    }

    default CompletableFuture<Optional<DialogueIntent>> interpretAsync(PreparedDialogueRequest request, Executor executor) {
        return CompletableFuture.completedFuture(Optional.empty());
    }
}
