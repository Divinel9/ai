package dev.aicompanion.mod.ai.emotion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class EmotionResetHandlerTest {
    @Test
    void testRestReset() {
        EmotionController controller = new EmotionController();
        controller.forceEmotion(EmotionState.AFRAID, 100, 20L);
        controller.getStressAccumulator().setStress(60.0D);
        new EmotionResetHandler().onRest(controller);
        assertEquals(EmotionState.CALM, controller.getCurrent());
        assertTrue(controller.getStressAccumulator().getStress() < 60.0D);
    }
}
