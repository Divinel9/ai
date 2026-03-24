package dev.aicompanion.mod.relationship;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class RelationshipDecayControllerTest {
    @Test
    void testIdleDecay() {
        RelationshipState state = new RelationshipState();
        RelationshipDecayController controller = new RelationshipDecayController();
        int before = state.trust();
        controller.applyIdleDecay(state, 48_000L);
        assertTrue(state.trust() <= before);
    }

    @Test
    void testDecayExemption() {
        RelationshipDecayController controller = new RelationshipDecayController();
        assertTrue(controller.isDecayExempt(95.0D, 1L));
        assertFalse(controller.isDecayExempt(10.0D, 10L));
    }

    @Test
    void testNeglectPenalty() {
        RelationshipState state = new RelationshipState();
        RelationshipDecayController controller = new RelationshipDecayController();
        int before = state.trust();
        controller.applyNeglectPenalty(state, 96_000L);
        assertTrue(state.trust() < before);
    }
}
