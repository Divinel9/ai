package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.combat.strategy.DefensiveStrategy;
import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class DefensiveStrategyTest {
    @Test void testShieldPosition() {
        assertEquals(new BlockPos(2, 64, 0), new DefensiveStrategy().getShieldPosition(new BlockPos(0, 64, 0), new BlockPos(5, 64, 0)));
    }

    @Test void testDefenseActions() {
        DefensiveStrategy strategy = new DefensiveStrategy();
        assertEquals(DefensiveStrategy.DefenseAction.RETREAT, strategy.getDefenseAction(0.2D, 1));
        assertEquals(DefensiveStrategy.DefenseAction.SHIELD_UP, strategy.getDefenseAction(0.8D, 4));
    }

    @Test
    void testShieldTimingAndRetreatHelpers() {
        DefensiveStrategy strategy = new DefensiveStrategy();
        assertTrue(strategy.shouldRaiseShield(5));
        assertTrue(strategy.shouldRaiseShield(3.0D, true));
        assertEquals(6, strategy.calculateCounterAttackWindow(100L, 104L));

        List<BlockPos> path = strategy.getRetreatPath(new BlockPos(0, 64, 0), new BlockPos(5, 64, 0));
        assertEquals(3, path.size());
        assertEquals(new BlockPos(-15, 64, 0), path.get(2));
    }

    @Test
    void testReengageAndProtectAlly() {
        DefensiveStrategy strategy = new DefensiveStrategy();
        assertTrue(strategy.shouldReengage(0.7D, true));
        assertEquals(new BlockPos(-2, 64, 0), strategy.getProtectAllyPosition(new BlockPos(0, 64, 0), new BlockPos(5, 64, 0)));
    }

    @Test
    void pressureAwareDefenseShiftsToRetreatAndSideCover() {
        DefensiveStrategy strategy = new DefensiveStrategy();
        assertEquals(DefensiveStrategy.DefenseAction.RETREAT, strategy.getDefenseAction(0.45D, 2, "creeper", 1, 1));
        assertEquals(DefensiveStrategy.DefenseAction.SHIELD_UP, strategy.getDefenseAction(0.8D, 2, "pillager", 3, 4));
        assertEquals(new BlockPos(0, 64, 2), strategy.getProtectAllyPosition(new BlockPos(0, 64, 0), new BlockPos(5, 64, 0), "pillager"));
    }
}
