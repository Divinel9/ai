package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.observation.ObservationManager;
import dev.aicompanion.mod.task.CompanionTask;
import java.util.List;
import org.junit.jupiter.api.Test;

final class AutonomousLearningBridgeTest {
    @Test
    void dangerPressureBiasesChoiceTowardSaferTask() {
        LearningEngine engine = new LearningEngine();
        ObservationManager observations = new ObservationManager();
        observations.captureSignal("observation:danger_surface:level=critical:reason=warden:severity=96", 100L, "autonomous");

        CompanionTask explore = new CompanionTask("EXPLORE_AREA", "explore", "test", new JsonObject(), 0L, "");
        CompanionTask observe = new CompanionTask("OBSERVE_WORLD", "observe", "test", new JsonObject(), 0L, "");

        CompanionTask chosen = new AutonomousLearningBridge().chooseBest(List.of(explore, observe), observations, engine);
        assertEquals("OBSERVE_WORLD", chosen.actionId());
    }

    @Test
    void bridgeStatusCarriesPressureAndRecentObservationKey() {
        ObservationManager observations = new ObservationManager();
        observations.captureSignal("observation:forecast:danger:radius=12:reason=night:severity=72", 100L, "autonomous");

        String status = new AutonomousLearningBridge().emitBridgeStatus(
            new CompanionTask("OBSERVE_WORLD", "observe", "test", new JsonObject(), 0L, ""),
            observations
        );

        assertTrue(status.contains("learning:autonomy:chosen=OBSERVE_WORLD"));
        assertTrue(status.contains(":pressure="));
        assertTrue(status.contains(":recent=observation_forecast"));
    }
}
