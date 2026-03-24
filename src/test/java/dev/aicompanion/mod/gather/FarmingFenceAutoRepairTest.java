package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class FarmingFenceAutoRepairTest {
    @Test
    void testDetectDamagedFence() {
        FarmingFenceAutoRepair repair = new FarmingFenceAutoRepair();

        List<String> plan = repair.planRepair(List.of(new BlockPos(1, 64, 0), new BlockPos(2, 64, 0)));

        assertEquals(2, plan.size());
        assertEquals("farm:fence_repair:priority=2:target=1,64,0", plan.get(0));
    }
}
