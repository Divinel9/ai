package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class AsyncDialogueOrchestratorIncompleteSentenceTest {
    @Test
    void incompleteSentenceWithoutContextNeedsFallback() {
        assertTrue(IncompleteSentenceHandler.isIncomplete("그거... 좀..."));
    }

    @Test
    void recoveredIntentKeepsPreviousSubaction() {
        IncompleteSentenceHandler handler = new IncompleteSentenceHandler();
        DialogueIntent previous = new KoreanIntentHeuristics().infer("크리퍼 막아줘", "크리퍼 막아줘").orElseThrow();
        java.util.UUID playerUuid = java.util.UUID.randomUUID();

        handler.recordSuccess(playerUuid, previous, 1000L);
        DialogueIntent recovered = handler.recoverFromContext(playerUuid, 2000L).orElseThrow();

        assertEquals("protect_player", recovered.subaction().orElseThrow());
    }

    @Test
    void expiredContextDoesNotRecover() {
        IncompleteSentenceHandler handler = new IncompleteSentenceHandler();
        DialogueIntent previous = new KoreanIntentHeuristics().infer("나무 캐줘", "나무 캐줘").orElseThrow();
        java.util.UUID playerUuid = java.util.UUID.randomUUID();

        handler.recordSuccess(playerUuid, previous, 1000L);

        assertTrue(handler.recoverFromContext(playerUuid, 40_000L).isEmpty());
    }
}
