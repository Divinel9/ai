package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.combat.strategy.LureCombatStrategy;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class LureCombatStrategyTest {
    @Test void testLureSingle() {
        LureCombatStrategy.LurePlan plan = new LureCombatStrategy().lureSingleTarget(null, new BlockPos(1, 64, 1));
        assertEquals(new BlockPos(1, 64, 1), plan.safePos());
        assertEquals(15, plan.lureDistance());
    }
}
