package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.memory.PlayerPreferenceProfile;
import java.util.List;
import org.junit.jupiter.api.Test;

final class DialogueContextTest {
    @Test
    void testPlayerPreferenceInjection() {
        DialogueContext context = new DialogueContext(null, null, "안녕");
        String status = context.injectPlayerPreferences(new PlayerPreferenceProfile("owner", "iron", "wheat", "cave", 0.5D, 0.5D, 3));
        assertTrue(status.contains("dialogue:preferences:gather=iron"));
    }

    @Test
    void separatesRelevantMemoriesFromRuntimeContextCodes() {
        DialogueContext context = new DialogueContext(null, null, "안녕")
            .withMemories(List.of("memory:test"))
            .withRuntimeContext(List.of("observation:danger_surface:level=critical"));

        assertEquals(List.of("memory:test"), context.relevantMemories());
        assertEquals(List.of("observation:danger_surface:level=critical"), context.runtimeContextCodes());
    }
}
