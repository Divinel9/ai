package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class AnnoyanceEscalatorTest {
    @Test void testEscalation() {
        AnnoyanceEscalator escalator = new AnnoyanceEscalator();
        assertEquals("dialogue:annoyance:mild", escalator.getAnnoyanceLevel(2));
        assertEquals("dialogue:annoyance:moderate", escalator.getAnnoyanceLevel(3));
        assertEquals("dialogue:annoyance:severe", escalator.getAnnoyanceLevel(5));
    }
}
