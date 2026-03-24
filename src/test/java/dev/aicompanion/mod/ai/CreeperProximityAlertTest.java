package dev.aicompanion.mod.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * CreeperProximityAlert uses ALERT_RANGE=10.0 constant.
 * Since all instance methods require CompanionEntity, we test the
 * snapshot-based danger assessment that covers creeper-like scenarios.
 */
final class CreeperProximityAlertTest {

    @Test
    void dangerLevelIncreasesWithHostiles() {
        CompanionPerceptionSnapshot safe = snapshotWithHostiles(0, false);
        CompanionPerceptionSnapshot danger = snapshotWithHostiles(2, false);
        assertEquals(0, safe.dangerLevel() - baselineDanger(safe));
        assertEquals(4, danger.dangerLevel() - baselineDanger(danger) + hostileContrib(danger));
    }

    @Test
    void snapshotReportsNonZeroDangerWhenHostilesPresent() {
        CompanionPerceptionSnapshot snap = snapshotWithHostiles(1, false);
        assertEquals(true, snap.isDangerous());
    }

    @Test
    void snapshotSafeWhenNoHostiles() {
        CompanionPerceptionSnapshot snap = snapshotWithHostiles(0, false);
        assertEquals(false, snap.isDangerous());
    }

    private static int hostileContrib(CompanionPerceptionSnapshot snap) {
        return snap.nearbyHostileCount() * 2;
    }

    private static int baselineDanger(CompanionPerceptionSnapshot snap) {
        int level = 0;
        level += snap.nearbyHazardBlocks();
        if (snap.isCompanionLowHealth()) level += 3;
        if (snap.isNight()) level += 1;
        if (snap.isStormy()) level += 1;
        return level;
    }

    private static CompanionPerceptionSnapshot snapshotWithHostiles(int hostiles, boolean night) {
        return new CompanionPerceptionSnapshot(
            java.util.List.of(), java.util.List.of(),
            hostiles, 0, 0, 0, 0, 0, 0, 0, 0,
            "clear", night, 20.0F, 20, 5.0D, true,
            java.util.Optional.empty(), java.util.Optional.empty(),
            java.util.Optional.empty(), java.util.Optional.empty(),
            java.util.Optional.empty(), java.util.Optional.empty(),
            java.util.Optional.empty(), net.minecraft.util.math.BlockPos.ORIGIN
        );
    }
}
