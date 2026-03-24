package dev.aicompanion.mod.dialogue.context;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class EnvironmentContextInjectorTest {
    private final EnvironmentContextInjector injector = new EnvironmentContextInjector();

    @Test
    void injectAddsEnvironmentKeys() {
        assertTrue(injector.inject(Map.of("input", "hi"), "plains", 6000L, "clear").containsKey("env_biome"));
    }

    @Test
    void morningTimeFormatsCorrectly() {
        assertEquals("morning", injector.formatTimeOfDay(6000L));
    }

    @Test
    void existingDialogueKeysAreKept() {
        assertEquals("hi", injector.inject(Map.of("input", "hi"), "plains", 6000L, "clear").get("input"));
    }
}
