package dev.aicompanion.mod.dialogue;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

public final class NoOpDialogueModelClient implements DialogueModelClient {
    @Override
    public Optional<DialogueIntent> interpret(DialogueContext context) {
        return Optional.empty();
    }

    @Override
    public Optional<PreparedDialogueRequest> prepare(DialogueContext context) {
        return Optional.empty();
    }

    @Override
    public CompletableFuture<Optional<DialogueIntent>> interpretAsync(PreparedDialogueRequest request, Executor executor) {
        return CompletableFuture.completedFuture(Optional.empty());
    }
}
