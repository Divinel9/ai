package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.dialogue.context.QueryCommandSplitter;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class ContextResolverPhase47Test {
    private final ContextResolver resolver = new ContextResolver();

    @Test
    void compoundSentenceParsingIsExposed() {
        assertEquals(List.of("다이아 캐", "집 지어줘"), resolver.parseCompoundSentences("다이아 캐고 집 지어줘"));
    }

    @Test
    void implicitIntentInferenceIsExposed() {
        assertEquals("gather:food", resolver.inferImplicitIntent("배고파", Map.of()).orElseThrow());
    }

    @Test
    void queryAndCommandSplitIsExposed() {
        QueryCommandSplitter.SplitResult result = resolver.splitQueryAndCommand("다이아 어디있어? 캐줘");
        assertEquals(1, result.queries().size());
        assertEquals(1, result.commands().size());
    }

    @Test
    void clarificationIsGeneratedForLowConfidence() {
        assertTrue(resolver.generateClarification("그거 해줘", 0.3D).isPresent());
    }
}
