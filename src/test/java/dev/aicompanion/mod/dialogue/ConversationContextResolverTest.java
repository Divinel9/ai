package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class ConversationContextResolverTest {
    @Test
    void resolvesMostRecentReferencedTurn() {
        List<PlayerConversationHistory.ConversationTurn> history = List.of(
            new PlayerConversationHistory.ConversationTurn("iron_ore 캐줘", "", 1L),
            new PlayerConversationHistory.ConversationTurn("diamond 캐줘", "", 2L)
        );

        assertEquals("diamond 캐줘", ConversationContextResolver.resolveReference("아까 말한 거 해줘", history).orElseThrow());
    }

    @Test
    void inputWithoutReferencePatternReturnsFalse() {
        assertFalse(ConversationContextResolver.hasReference("나무 캐줘"));
    }

    @Test
    void emptyHistoryCannotResolveReference() {
        assertTrue(ConversationContextResolver.resolveReference("그거 해줘", List.of()).isEmpty());
    }
}
