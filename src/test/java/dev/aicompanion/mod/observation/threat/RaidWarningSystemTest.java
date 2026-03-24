package dev.aicompanion.mod.observation.threat;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class RaidWarningSystemTest {
    @Test
    void testActiveRaidDetected() {
        assertTrue(RaidWarningSystem.detectRaid(6, BlockPos.ORIGIN).isPresent());
    }

    @Test
    void severityAndStatusReflectWavePressure() {
        RaidWarningSystem system = new RaidWarningSystem();
        RaidWarningSystem.RaidAlert alert = new RaidWarningSystem.RaidAlert(BlockPos.ORIGIN, 3, 6, true);
        assertTrue(system.severityScore(alert) > 50);
        assertEquals("observation:raid:level=danger:wave=3:raiders=6", system.emitCode(alert));
    }
}
