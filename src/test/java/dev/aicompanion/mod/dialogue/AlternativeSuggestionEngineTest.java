package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class AlternativeSuggestionEngineTest {
    @Test void suggestsGatherForMining() { assertEquals("dialogue:suggest_alternative:gather", AlternativeSuggestionEngine.suggestAlternative("mining")); }
    @Test void returnsNoAlternativeWhenMissing() { assertEquals("dialogue:no_alternative", AlternativeSuggestionEngine.suggestAlternative("unknown")); }
    @Test void hasAtLeastFourMappings() { assertTrue(AlternativeSuggestionEngine.ALTERNATIVE_MAP.size() >= 4); }
}
