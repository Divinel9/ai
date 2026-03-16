package dev.aicompanion.mod.action;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.junit.jupiter.api.Test;

final class ActionRegistryDeicticDigAnchorTest {
    @Test
    void detectsDeicticTerrainMiningUtterances() {
        assertTrue(ActionRegistry.shouldUseDeicticTerrainAnchor("\uAC70\uAE30 \uBE14\uB85D \uD558\uB098\uB9CC \uCE90", "", "dig near player"));
        assertTrue(ActionRegistry.shouldUseDeicticTerrainAnchor("\uC774 \uC55E\uC5D0 \uC788\uB294 \uBE14\uB85D \uAE68", "", "dig near player"));
        assertTrue(ActionRegistry.shouldUseDeicticTerrainAnchor("break that block", "", "dig near player"));
        assertFalse(ActionRegistry.shouldUseDeicticTerrainAnchor("mine stone near player", "stone", "mine stone near player"));
    }

    @Test
    void parsesSerializedTerrainAnchorPositions() {
        assertEquals(new BlockPos(3, 64, -2), ActionRegistry.parseTerrainAnchorPos("3,64,-2").orElseThrow());
        assertEquals(new BlockPos(-5, 70, 11), ActionRegistry.parseTerrainAnchorPos(" -5, 70, 11 ").orElseThrow());
        assertTrue(ActionRegistry.parseTerrainAnchorPos("").isEmpty());
        assertTrue(ActionRegistry.parseTerrainAnchorPos("1,2").isEmpty());
    }

    @Test
    void derivesForwardFallbackTerrainAnchorFromOwnerFacing() {
        assertEquals(new BlockPos(0, 64, -2), ActionRegistry.forwardTerrainAnchorForTest(new BlockPos(0, 64, 0), Direction.NORTH, 2));
        assertEquals(new BlockPos(2, 64, 0), ActionRegistry.forwardTerrainAnchorForTest(new BlockPos(0, 64, 0), Direction.EAST, 2));
    }
}
