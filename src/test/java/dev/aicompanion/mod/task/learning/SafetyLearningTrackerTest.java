package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class SafetyLearningTrackerTest {
    @Test
    void testLavaIncidentLearned() {
        SafetyLearningTracker tracker = new SafetyLearningTracker();
        tracker.recordSafetyIncident("lava", "cave", true);
        tracker.recordSafetyIncident("lava", "cave", true);
        tracker.recordSafetyIncident("lava", "cave", false);

        assertTrue(tracker.getSafetyScore("cave") > 0.6f);
    }

    @Test
    void skeletonAndWitchStrategiesAreLearnedOnSharedSafetySurface() {
        SafetyLearningTracker tracker = new SafetyLearningTracker();
        tracker.recordSafetyIncident("skeleton", "combat", "shield", true, 0.2D);
        tracker.recordSafetyIncident("skeleton", "combat", "shield", true, 0.2D);
        tracker.recordSafetyIncident("skeleton", "combat", "melee", false, 1.0D);
        tracker.recordSafetyIncident("witch", "swamp", "potion_avoid", true, 0.3D);

        assertEquals("shield", tracker.recommendStrategy("skeleton"));
        assertEquals("potion_avoid", tracker.recommendStrategy("witch"));
        assertTrue(tracker.incidentRisk("combat", "skeleton") > 0.0D);
        assertTrue(tracker.statusCode("skeleton", "combat").contains("strategy=shield"));
    }
}
