package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class IntentResolverTest {
    @Test void testComplexIntent() {
        IntentResolver.ResolvedIntent resolved = new IntentResolver().resolveIntent("화나니까 저거 처리해 빨리");
        assertEquals(UrgencyParser.Priority.HIGH, resolved.priority());
        assertTrue(resolved.task().contains("화나니까 저거 처리해"));
    }
}
