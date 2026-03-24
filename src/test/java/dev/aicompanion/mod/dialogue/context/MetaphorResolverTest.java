package dev.aicompanion.mod.dialogue.context;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class MetaphorResolverTest {
    private final MetaphorResolver resolver = new MetaphorResolver();

    @Test
    void registeredMetaphorResolves() {
        assertEquals("utility:extinguish", resolver.resolve("불 좀 꺼줘").orElseThrow());
    }

    @Test
    void plainSentenceDoesNotResolve() {
        assertTrue(resolver.resolve("그냥 가자").isEmpty());
    }

    @Test
    void metaphorCheckMatchesRegisteredPhrase() {
        assertTrue(resolver.isMetaphor("길 좀 터줘"));
    }
}
