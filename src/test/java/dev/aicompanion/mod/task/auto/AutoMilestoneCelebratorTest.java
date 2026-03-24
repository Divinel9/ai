package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class AutoMilestoneCelebratorTest {
    @Test
    void testFirstDiamondCelebration() {
        AutoMilestoneCelebrator celebrator = new AutoMilestoneCelebrator();

        String celebration = celebrator.celebrate("diamond", 1, 0L).orElseThrow();

        assertEquals("milestone:diamond:value=1", celebration);
        assertTrue(celebrator.celebrate("diamond", 2, 100L).isEmpty());
    }
}
