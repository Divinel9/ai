package dev.aicompanion.mod.ai;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Optional;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

/**
 * LightLevelChecker uses DARK_THRESHOLD=7.
 * Test hazard block counts in snapshot as proxy for darkness danger.
 */
final class LightLevelCheckerTest {

    @Test
    void hazardBlocksContributeToDanger() {
        CompanionPerceptionSnapshot noHazard = withHazardBlocks(0);
        CompanionPerceptionSnapshot someHazard = withHazardBlocks(3);
        assertTrue(someHazard.dangerLevel() > noHazard.dangerLevel());
    }

    @Test
    void manyHazardsIsDangerous() {
        CompanionPerceptionSnapshot snap = withHazardBlocks(5);
        assertTrue(snap.isDangerous());
    }

    @Test
    void noHazardsNotDangerous() {
        CompanionPerceptionSnapshot snap = withHazardBlocks(0);
        assertFalse(snap.isDangerous());
    }

    @Test
    void dangerLevelIncludesHazardContribution() {
        CompanionPerceptionSnapshot snap = withHazardBlocks(4);
        assertEquals(4, snap.dangerLevel());
    }

    private static CompanionPerceptionSnapshot withHazardBlocks(int hazards) {
        return new CompanionPerceptionSnapshot(
            List.of(), List.of(),
            0, 0, 0, 0, hazards, 0, 0, 0, 0,
            "clear", false, 20.0F, 20, 5.0D, true,
            Optional.empty(), Optional.empty(), Optional.empty(),
            Optional.empty(), Optional.empty(), Optional.empty(),
            Optional.empty(), BlockPos.ORIGIN
        );
    }
}
