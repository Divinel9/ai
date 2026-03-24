package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class AutoBridgeBuilderTest {
    @Test
    void testGapBridgePlanned() {
        AutoBridgeBuilder.BridgePlan plan = new AutoBridgeBuilder().planBridge(null, BlockPos.ORIGIN, new BlockPos(3, 0, 0)).orElseThrow();
        assertEquals(4, plan.placements().size());
    }
}
