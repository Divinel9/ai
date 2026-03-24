package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class AnimalEmergencyEvacuationTest {
    @Test
    void testPlanEvacuation() {
        AnimalEmergencyEvacuation evacuation = new AnimalEmergencyEvacuation();

        AnimalEmergencyEvacuation.EvacuationPlan plan = evacuation.planEvacuation(new BlockPos(1, 64, 1), "fire", new BlockPos(8, 64, 8));

        assertEquals("animal:evacuate:threat=fire:from=1,64,1:to=8,64,8:priority=1:distance=14", evacuation.emitCode(plan));
    }
}
