package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class TradeVillagerScheduleAwarenessTest {
    @Test
    void testIsVillagerAvailable() {
        TradeVillagerScheduleAwareness awareness = new TradeVillagerScheduleAwareness();

        assertTrue(awareness.isVillagerAvailable(6000L));
        assertFalse(awareness.isVillagerAvailable(13000L));
        assertEquals("trade:schedule:available=false:time=13000", awareness.emitCode(13000L));
    }
}
