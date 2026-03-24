package dev.aicompanion.mod.task.quality;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class ImprovementSuggestionEngineTest {
    @Test
    void testSuggestionGenerated() {
        List<String> suggestions = new ImprovementSuggestionEngine().suggestImprovements(
            Map.of("path", 0.45f, "combat", 0.85f),
            Map.of("path", 0.70f, "combat", 0.80f)
        );

        assertFalse(suggestions.isEmpty());
        assertTrue(suggestions.get(0).startsWith("quality:suggestion:metric=path"));
    }
}
