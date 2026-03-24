package dev.aicompanion.mod.ai;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

/**
 * HostileGroupDetector uses GROUP_THRESHOLD=3.
 * Test the snapshot's isCriticallyDangerous which uses the same threshold.
 */
final class HostileGroupDetectorTest {

    @Test
    void belowThresholdNotCritical() {
        CompanionPerceptionSnapshot snap = withHostiles(2);
        assertFalse(snap.isCriticallyDangerous());
    }

    @Test
    void atThresholdIsCritical() {
        CompanionPerceptionSnapshot snap = withHostiles(3);
        assertTrue(snap.isCriticallyDangerous());
    }

    @Test
    void aboveThresholdIsCritical() {
        CompanionPerceptionSnapshot snap = withHostiles(5);
        assertTrue(snap.isCriticallyDangerous());
    }

    @Test
    void singleHostileWithLowHealthIsCritical() {
        CompanionPerceptionSnapshot snap = new CompanionPerceptionSnapshot(
            List.of(), List.of(),
            1, 0, 0, 0, 0, 0, 0, 0, 0,
            "clear", false, 5.0F, 20, 5.0D, true,
            Optional.empty(), Optional.empty(), Optional.empty(),
            Optional.empty(), Optional.empty(), Optional.empty(),
            Optional.empty(), BlockPos.ORIGIN
        );
        assertTrue(snap.isCriticallyDangerous());
    }

    private static CompanionPerceptionSnapshot withHostiles(int count) {
        return new CompanionPerceptionSnapshot(
            List.of(), List.of(),
            count, 0, 0, 0, 0, 0, 0, 0, 0,
            "clear", false, 20.0F, 20, 5.0D, true,
            Optional.empty(), Optional.empty(), Optional.empty(),
            Optional.empty(), Optional.empty(), Optional.empty(),
            Optional.empty(), BlockPos.ORIGIN
        );
    }
}
