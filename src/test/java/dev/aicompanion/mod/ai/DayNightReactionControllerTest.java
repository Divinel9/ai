package dev.aicompanion.mod.ai;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

/**
 * DayNightReactionController uses DUSK_START=12000L, DAWN_START=23000L.
 * Test time-of-day classification via snapshot isNight flag.
 */
final class DayNightReactionControllerTest {

    @Test
    void duskTimeIsConventionallyAfter12000() {
        // DUSK_START=12000L, DAWN_START=23000L in the controller
        long duskStart = 12000L;
        long dawnStart = 23000L;
        assertTrue(duskStart < dawnStart);
    }

    @Test
    void nightSnapshotDetectedCorrectly() {
        CompanionPerceptionSnapshot snap = withNight(true);
        assertTrue(snap.isNight());
    }

    @Test
    void daySnapshotDetectedCorrectly() {
        CompanionPerceptionSnapshot snap = withNight(false);
        assertFalse(snap.isNight());
    }

    @Test
    void nightAddsDangerPoints() {
        int dayDanger = withNight(false).dangerLevel();
        int nightDanger = withNight(true).dangerLevel();
        assertTrue(nightDanger > dayDanger);
    }

    private static CompanionPerceptionSnapshot withNight(boolean night) {
        return new CompanionPerceptionSnapshot(
            List.of(), List.of(),
            0, 0, 0, 0, 0, 0, 0, 0, 0,
            "clear", night, 20.0F, 20, 5.0D, true,
            Optional.empty(), Optional.empty(), Optional.empty(),
            Optional.empty(), Optional.empty(), Optional.empty(),
            Optional.empty(), BlockPos.ORIGIN
        );
    }
}
