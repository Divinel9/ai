package dev.aicompanion.mod.relationship;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class BetrayalDetectorTest {
    @Test
    void testBetrayalDetection() {
        RelationshipState state = new RelationshipState();
        BetrayalDetector detector = new BetrayalDetector();
        detector.onPlayerAttackCompanion(4.0D, state);
        assertTrue(state.betrayalCount() > 0);
        assertTrue(state.trust() < 10);
    }

    @Test
    void testBetrayalEscalation() {
        assertEquals("rel.betrayal.hostile", new BetrayalDetector().escalateBetrayalResponse(10));
    }
}
