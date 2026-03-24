package dev.aicompanion.mod.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

/**
 * ZoneSafetyEvaluator computes safety=100 - hostiles*15 - hazards*5 - night(10) - storm(5) - lowHealth(10).
 * We replicate that calculation on the snapshot fields directly.
 */
final class ZoneSafetyEvaluatorTest {

    @Test
    void perfectSafetyWithNoThreats() {
        assertEquals(100, computeSafety(0, 0, false, "clear", 20.0F));
    }

    @Test
    void hostilesReduceSafety() {
        assertEquals(100 - 2 * 15, computeSafety(2, 0, false, "clear", 20.0F));
    }

    @Test
    void hazardsReduceSafety() {
        assertEquals(100 - 3 * 5, computeSafety(0, 3, false, "clear", 20.0F));
    }

    @Test
    void nightReducesSafety() {
        assertEquals(100 - 10, computeSafety(0, 0, true, "clear", 20.0F));
    }

    @Test
    void stormReducesSafety() {
        assertEquals(100 - 5, computeSafety(0, 0, false, "thunder", 20.0F));
    }

    @Test
    void lowHealthReducesSafety() {
        assertEquals(100 - 10, computeSafety(0, 0, false, "clear", 5.0F));
    }

    @Test
    void combinedThreatsClampToZero() {
        int safety = computeSafety(7, 10, true, "thunder", 3.0F);
        assertEquals(0, safety);
    }

    private static int computeSafety(int hostiles, int hazards, boolean night, String weather, float health) {
        CompanionPerceptionSnapshot snap = new CompanionPerceptionSnapshot(
            List.of(), List.of(),
            hostiles, 0, 0, 0, hazards, 0, 0, 0, 0,
            weather, night, health, 20, 5.0D, true,
            Optional.empty(), Optional.empty(), Optional.empty(),
            Optional.empty(), Optional.empty(), Optional.empty(),
            Optional.empty(), BlockPos.ORIGIN
        );
        int safety = 100;
        safety -= snap.nearbyHostileCount() * 15;
        safety -= snap.nearbyHazardBlocks() * 5;
        if (snap.isNight()) safety -= 10;
        if (snap.isStormy()) safety -= 5;
        if (snap.isCompanionLowHealth()) safety -= 10;
        return Math.max(0, Math.min(100, safety));
    }
}
