package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

final class IncompleteSentenceHandlerTest {
    @Test
    void detectsEllipsisFragmentAsIncomplete() {
        assertTrue(IncompleteSentenceHandler.isIncomplete("그거... 좀..."));
    }

    @Test
    void ignoresCompleteSentence() {
        assertFalse(IncompleteSentenceHandler.isIncomplete("나무 캐줘"));
    }

    @Test
    void recoversMostRecentSuccessfulIntentInsideTtl() {
        IncompleteSentenceHandler handler = new IncompleteSentenceHandler();
        UUID playerUuid = UUID.randomUUID();
        DialogueIntent intent = new KoreanIntentHeuristics().infer("나무 캐줘", "나무 캐줘").orElseThrow();

        handler.recordSuccess(playerUuid, intent, 1000L);
        Optional<DialogueIntent> recovered = handler.recoverFromContext(playerUuid, 2000L);

        assertTrue(recovered.isPresent());
        assertEquals("gather_resource", recovered.orElseThrow().subaction().orElse(""));
    }

    @Test
    void testIncompleteHandling() {
        IncompleteSentenceHandler handler = new IncompleteSentenceHandler();
        assertTrue(handler.handleIncomplete("나무...", List.of("나무 캐줘", "돌 모아줘")).startsWith("nlu.incomplete:context="));
    }
}
