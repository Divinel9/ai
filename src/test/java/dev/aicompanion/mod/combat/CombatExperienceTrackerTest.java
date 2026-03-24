package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.combat.strategy.CombatExperienceTracker;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class CombatExperienceTrackerTest {
    @Test
    void testRecordCombat() {
        CombatExperienceTracker tracker = new CombatExperienceTracker();
        tracker.recordCombat("zombie", true, 10, 3);
        assertEquals(1, tracker.records().size());
    }

    @Test
    void testDeathRecording() {
        CombatExperienceTracker tracker = new CombatExperienceTracker();
        tracker.recordDeath("creeper", 0.0D, new BlockPos(0, 64, 0));
        tracker.recordDeath("creeper", 0.0D, new BlockPos(1, 64, 0));
        assertEquals(0.4D, tracker.getLearnedCaution("creeper"), 1.0E-6D);
        assertTrue(tracker.isDeathHotspot(new BlockPos(0, 64, 1)));
    }
}
