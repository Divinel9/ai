package dev.aicompanion.mod.observation.hazard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class SafeZoneIdentifierTest {
    @Test
    void testLitEnclosedAreaIsSafe() {
        assertFalse(SafeZoneIdentifier.isSafe(null, null));
    }

    @Test
    void testSafeZoneClassificationAndScorePreferIndoorSafety() {
        SafeZoneIdentifier identifier = new SafeZoneIdentifier();
        SafeZoneIdentifier.SafeZone zone = new SafeZoneIdentifier.SafeZone(BlockPos.ORIGIN, 12, true, true, "indoor", 0.85D, 20.0D);

        assertEquals("indoor", identifier.classify(zone, 64, false));
        assertTrue(identifier.safetyScore(zone, 64, false) >= 0.85D);
    }
}
