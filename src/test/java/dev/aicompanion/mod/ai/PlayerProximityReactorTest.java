package dev.aicompanion.mod.ai;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

/**
 * PlayerProximityReactor uses FAR_DISTANCE_SQ=400.0 (20 blocks), CLOSE_DISTANCE_SQ=25.0 (5 blocks).
 * Test via snapshot's ownerDistance and isOwnerFarAway (threshold=18.0).
 */
final class PlayerProximityReactorTest {

    @Test
    void closeDistanceNotFar() {
        CompanionPerceptionSnapshot snap = withOwnerDistance(5.0D);
        assertFalse(snap.isOwnerFarAway());
    }

    @Test
    void farDistanceIsFar() {
        CompanionPerceptionSnapshot snap = withOwnerDistance(25.0D);
        assertTrue(snap.isOwnerFarAway());
    }

    @Test
    void exactThresholdNotFar() {
        CompanionPerceptionSnapshot snap = withOwnerDistance(18.0D);
        assertFalse(snap.isOwnerFarAway());
    }

    @Test
    void justAboveThresholdIsFar() {
        CompanionPerceptionSnapshot snap = withOwnerDistance(18.1D);
        assertTrue(snap.isOwnerFarAway());
    }

    private static CompanionPerceptionSnapshot withOwnerDistance(double distance) {
        return new CompanionPerceptionSnapshot(
            List.of(), List.of(),
            0, 0, 0, 0, 0, 0, 0, 0, 0,
            "clear", false, 20.0F, 20, distance, true,
            Optional.empty(), Optional.empty(), Optional.empty(),
            Optional.empty(), Optional.empty(), Optional.empty(),
            Optional.empty(), BlockPos.ORIGIN
        );
    }
}
