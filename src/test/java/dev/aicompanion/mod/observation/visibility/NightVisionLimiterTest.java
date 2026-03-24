package dev.aicompanion.mod.observation.visibility;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class NightVisionLimiterTest {
    private final NightVisionLimiter limiter = new NightVisionLimiter();

    @Test
    void nightHalvesRadius() {
        assertEquals(8, limiter.getEffectiveRadius(16, 15000L, false));
    }

    @Test
    void torchAddsBonusAtNight() {
        assertEquals(12, limiter.getEffectiveRadius(16, 15000L, true));
    }

    @Test
    void dayKeepsBaseRadius() {
        assertEquals(16, limiter.getEffectiveRadius(16, 6000L, false));
    }

    @Test
    void multipleTorchesUseCappedBonus() {
        assertEquals(17, limiter.getEffectiveRadius(16, true, 4));
    }
}
