package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class FarmingLightManagerTest {
    @Test
    void testPlanLighting() {
        FarmingLightManager manager = new FarmingLightManager();

        List<BlockPos> plan = manager.planLighting(new BlockPos(0, 64, 0), new BlockPos(6, 64, 6), FarmingLightManager.LIGHT_PLACEMENT_INTERVAL);

        assertEquals(List.of(
            new BlockPos(0, 65, 0),
            new BlockPos(0, 65, 6),
            new BlockPos(6, 65, 0),
            new BlockPos(6, 65, 6)
        ), plan);
    }
}
