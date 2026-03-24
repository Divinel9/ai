package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.combat.strategy.TerrainCombatStrategy;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class TerrainCombatStrategyTest {
    @Test void testHighGround() {
        assertEquals(new BlockPos(0, 66, 8), new TerrainCombatStrategy().findHighGround(new BlockPos(0, 64, 0), 8));
    }

    @Test void testLavaCombat() {
        assertTrue(new TerrainCombatStrategy().canFightNearLava(true));
    }
}
