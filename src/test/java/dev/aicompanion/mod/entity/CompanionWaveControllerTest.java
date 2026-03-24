package dev.aicompanion.mod.entity;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class CompanionWaveControllerTest {
    @Test void notWavingInitially() {
        assertFalse(new CompanionWaveController().isWaving());
    }

    @Test void wavingAfterStart() {
        CompanionWaveController c = new CompanionWaveController();
        c.startWave();
        assertTrue(c.isWaving());
    }

    @Test void waveEndsAfterDuration() {
        CompanionWaveController c = new CompanionWaveController();
        c.startWave();
        for (int i = 0; i < CompanionWaveController.waveDuration(); i++) c.tick();
        assertFalse(c.isWaving());
    }

    @Test void armSwingProgressDecreasesOverTime() {
        CompanionWaveController c = new CompanionWaveController();
        c.startWave();
        float first = c.armSwingProgress();
        c.tick();
        assertTrue(c.armSwingProgress() < first);
    }
}
