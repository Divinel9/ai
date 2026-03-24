package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CombatAmbushDetectorTest {
    @Test
    void warnsForCloseUnseenThreat() {
        CombatAmbushDetector detector = new CombatAmbushDetector();

        CombatAmbushDetector.AmbushPlan plan = detector.analyze(0, 2, 4.0D, 30.0D, false);

        assertTrue(plan.shouldWarn());
    }

    @Test
    void repositionsForRearAmbushWhileOwnerLost() {
        CombatAmbushDetector detector = new CombatAmbushDetector();

        CombatAmbushDetector.AmbushPlan plan = detector.analyze(2, 1, 5.0D, 140.0D, true);

        assertTrue(plan.shouldWarn());
        assertTrue(plan.shouldReposition());
    }
}
