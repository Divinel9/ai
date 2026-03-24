package dev.aicompanion.mod.observation.scanner;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class NightfallCountdownTest {
    @Test
    void testMiddayReturnsCorrectTicks() {
        NightfallCountdown countdown = new NightfallCountdown();
        assertEquals(7000, countdown.getTicksUntilNight(6000L));
    }
}
