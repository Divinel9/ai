package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.combat.strategy.MobSpecificStrategy;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

final class MobSpecificStrategyTest {
    @Test
    void testCreeperStrategy() {
        MobSpecificStrategy.Strategy strategy = new MobSpecificStrategy().getCreeperStrategy();
        assertEquals(8, strategy.distance());
        assertEquals("bow", strategy.preferredWeapon());
    }

    @Test
    void testEndermanStrategy() {
        MobSpecificStrategy.Strategy strategy = new MobSpecificStrategy().getEndermanStrategy();
        assertTrue(strategy.minLookPitch() >= 45.0D);
    }

    @Test
    void testWitherSkeletonStrategy() {
        MobSpecificStrategy.Strategy strategy = new MobSpecificStrategy().getWitherSkeletonStrategy();
        assertTrue(strategy.shield());
        assertEquals(3, strategy.distance());
    }

    @Test
    void testBossStrategy() {
        MobSpecificStrategy.Strategy strategy = new MobSpecificStrategy().getBossStrategy("wither");
        assertEquals(12, strategy.distance());
        assertEquals(40, strategy.intervalTicks());
    }

    @Test
    void testCreeperDistanceHandling() {
        MobSpecificStrategy strategy = new MobSpecificStrategy();
        assertEquals("combat.creeper:flee", strategy.handleCreeperThreat(2.0D, false));
        assertEquals("combat.creeper:back_off", strategy.handleCreeperThreat(6.0D, true));
    }

    @Test
    void testSkeletonStrafe() {
        MobSpecificStrategy strategy = new MobSpecificStrategy();
        assertEquals("strafe.left", strategy.calculateStrafeDirection(new Vec3d(10.0D, 64.0D, 0.0D), Vec3d.ZERO));
    }

    @Test
    void testEndermanGazeAvoidance() {
        MobSpecificStrategy strategy = new MobSpecificStrategy();
        assertTrue(strategy.shouldAvoidEndermanGaze("enderman", 8.0D));
        assertFalse(strategy.shouldAvoidEndermanGaze("zombie", 8.0D));
    }

    @Test
    void testWitherSkeletonStrategyDecision() {
        MobSpecificStrategy strategy = new MobSpecificStrategy();
        assertEquals("combat.wither_skeleton:use_milk", strategy.handleWitherSkeletonThreat(true, 0.4D));
        assertEquals("combat.wither_skeleton:retreat", strategy.handleWitherSkeletonThreat(false, 0.4D));
    }
}
