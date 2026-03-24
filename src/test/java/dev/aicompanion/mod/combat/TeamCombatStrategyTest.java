package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.combat.strategy.TeamCombatStrategy;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

final class TeamCombatStrategyTest {
    @Test
    void testFlankingPosition() {
        BlockPos flank = new TeamCombatStrategy().getFlankingPosition(new BlockPos(0, 64, 0), new BlockPos(5, 64, 0));
        assertEquals(new BlockPos(8, 64, 0), flank);
    }

    @Test
    void testFlankPositionCalculation() {
        Vec3d flank = new TeamCombatStrategy().calculateFlankPosition(new Vec3d(10.0D, 64.0D, 0.0D), Vec3d.ZERO);
        assertEquals(10.0D, flank.x, 1.0E-6D);
        assertEquals(4.0D, flank.z, 1.0E-6D);
    }

    @Test
    void testCoordinatedAttackTiming() {
        assertTrue(new TeamCombatStrategy().isCoordinatedAttackReady(3.0D, 4.0D));
    }
}
