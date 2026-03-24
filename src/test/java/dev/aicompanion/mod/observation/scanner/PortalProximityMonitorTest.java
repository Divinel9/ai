package dev.aicompanion.mod.observation.scanner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class PortalProximityMonitorTest {
    @Test
    void testNetherPortalNearby() {
        var portal = PortalProximityMonitor.fromSample("nether", 6, new BlockPos(6, 64, 0));
        assertTrue(portal.isPresent());
        assertEquals("nether", portal.get().type());
    }
}
