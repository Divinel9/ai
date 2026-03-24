package dev.aicompanion.mod.dialogue;

import java.util.List;

/**
 * Sealed interface for opaque prepared HTTP requests in the async dialogue pipeline.
 *
 * Both OpenAI and Claude clients produce their own PreparedRequest records that
 * implement this interface, allowing AsyncDialogueOrchestrator and PlannerLoop
 * to remain provider-agnostic.
 */
public interface PreparedDialogueRequest {

    String originalMessage();
    String playerName();
    String apiKeySource();
    default List<String> teachings() {
        return List.of();
    }

    default PreparedDialogueRequest withTeachings(List<String> teachings) {
        return this;
    }

    default String providerTag() {
        return getClass().getSimpleName();
    }
}
