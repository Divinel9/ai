package dev.aicompanion.mod.relationship;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class ApologyForgivenessCycleTest {
    @Test
    void testApologyDetection() {
        assertEquals("rel.apology_detect", new ApologyForgivenessCycle().detectApology("dialogue:social:apology"));
    }

    @Test
    void testForgivenessEligibility() {
        assertTrue(new ApologyForgivenessCycle().canForgive(2, 20.0D, 20_000L));
    }
}
