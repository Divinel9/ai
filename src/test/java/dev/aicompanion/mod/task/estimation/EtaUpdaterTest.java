package dev.aicompanion.mod.task.estimation;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class EtaUpdaterTest {
    @Test
    void testEtaDecreasesWithProgress() {
        int eta = EtaUpdater.updateEta(0.5f, 200L);
        assertTrue(eta <= 200);
    }
}
