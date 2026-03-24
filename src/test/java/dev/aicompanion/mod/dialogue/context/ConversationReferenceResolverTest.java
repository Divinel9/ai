package dev.aicompanion.mod.dialogue.context;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class ConversationReferenceResolverTest {
    private final ConversationReferenceResolver resolver = new ConversationReferenceResolver();

    @Test
    void resolvesRecentReference() {
        assertEquals("다이아몬드 발견", resolver.resolve("그거 캐줘", List.of("철", "다이아몬드 발견")).orElseThrow());
    }

    @Test
    void sentenceWithoutReferenceReturnsEmpty() {
        assertTrue(resolver.resolve("다이아 캐줘", List.of("다이아")).isEmpty());
    }

    @Test
    void emptyContextReturnsEmpty() {
        assertTrue(resolver.resolve("그거 캐줘", List.of()).isEmpty());
    }

    @Test
    void testPronounResolution() {
        assertEquals("철 캐기", resolver.resolvePronoun("그거 더 해", List.of("나무 심기", "철 캐기")).orElseThrow());
    }

    @Test
    void testReferentInference() {
        assertEquals("다이아몬드", resolver.inferReferent("저거", "채굴", "다이아몬드").orElseThrow());
    }
}
