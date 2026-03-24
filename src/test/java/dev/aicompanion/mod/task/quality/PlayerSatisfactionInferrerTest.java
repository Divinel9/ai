package dev.aicompanion.mod.task.quality;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class PlayerSatisfactionInferrerTest {
    @Test
    void testHighCompletionHighSatisfaction() {
        float satisfaction = new PlayerSatisfactionInferrer().inferSatisfaction(
            List.of("task:complete", "player:affirmed"),
            0.95f
        );

        assertTrue(satisfaction > 0.8f);
    }
}
