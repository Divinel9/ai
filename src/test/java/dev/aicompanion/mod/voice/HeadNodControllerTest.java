package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class HeadNodControllerTest {
    @Test void speakingProducesPitchOffsets() {
        HeadNodController controller = new HeadNodController();
        assertTrue(controller.tick(true, 0L).isPresent());
        assertNotEquals(controller.calculatePitch(0L), controller.calculatePitch(5L));
    }

    @Test void silenceProducesNoPitchOffset() {
        assertFalse(new HeadNodController().tick(false, 10L).isPresent());
    }
}
