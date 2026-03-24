package dev.aicompanion.mod.observation.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class PlayerActionPredictorTest {
    @Test
    void testMiningPredictsMining() {
        PlayerActionPredictor.ActionPrediction prediction = new PlayerActionPredictor().predictNext(
            null,
            List.of("mining", "mining", "crafting")
        );
        assertEquals("mining", prediction.action());
        assertTrue(prediction.confidence() >= 0.66F);
    }
}
