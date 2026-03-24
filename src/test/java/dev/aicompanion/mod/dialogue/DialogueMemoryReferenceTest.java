package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class DialogueMemoryReferenceTest {
    @Test
    void buildsReferenceReplyFromRecentTopic() {
        DialogueMemoryReference reference = new DialogueMemoryReference();
        reference.recordConversation("diamond cave", "ok", 10L);
        assertTrue(reference.buildReferenceReply("diamond").isPresent());
    }
}
