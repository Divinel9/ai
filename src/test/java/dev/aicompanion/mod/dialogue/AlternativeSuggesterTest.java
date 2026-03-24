package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class AlternativeSuggesterTest {
    @Test void testAlternative() {
        assertEquals("dialogue:suggest:alternative:mining", new AlternativeSuggester().suggestAlternative("mining"));
    }
}
