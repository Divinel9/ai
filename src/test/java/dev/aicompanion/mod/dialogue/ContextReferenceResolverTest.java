package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class ContextReferenceResolverTest {

    @Test
    void resolvesActionReference() {
        String result = ContextReferenceResolver.resolveReference("그거 다시 해줘", "나무 캐기", null);
        assertEquals("나무 캐기 다시 해줘", result);
    }

    @Test
    void resolvesLocationReference() {
        String result = ContextReferenceResolver.resolveReference("거기 가줘", null, "산 꼭대기");
        assertEquals("산 꼭대기 가줘", result);
    }

    @Test
    void resolvesBothReferences() {
        String result = ContextReferenceResolver.resolveReference("거기에서 그거 해줘", "채굴", "동굴");
        assertEquals("동굴에서 채굴 해줘", result);
    }

    @Test
    void noReferenceUnchanged() {
        String result = ContextReferenceResolver.resolveReference("나무 캐줘", "이전 행동", "이전 장소");
        assertEquals("나무 캐줘", result);
    }

    @Test
    void nullTextReturnsEmpty() {
        assertEquals("", ContextReferenceResolver.resolveReference(null, "a", "b"));
    }

    @Test
    void nullContextLeavesReference() {
        String result = ContextReferenceResolver.resolveReference("그거 해줘", null, null);
        assertEquals("그거 해줘", result);
    }
}
