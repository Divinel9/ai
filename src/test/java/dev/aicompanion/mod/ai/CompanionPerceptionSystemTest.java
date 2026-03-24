package dev.aicompanion.mod.ai;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

class CompanionPerceptionSystemTest {
    @Test
    void acceptsTargetsInsideHorizontalAndVerticalFov() {
        assertTrue(CompanionPerceptionSystem.isWithinFovForTest(0.0D, 0.0D, Vec3d.ZERO, new Vec3d(0.0D, 0.0D, 4.0D), 120.0D, 60.0D));
        assertFalse(CompanionPerceptionSystem.isWithinFovForTest(0.0D, 0.0D, Vec3d.ZERO, new Vec3d(4.0D, 0.0D, 0.0D), 120.0D, 60.0D));
        assertFalse(CompanionPerceptionSystem.isWithinFovForTest(0.0D, 0.0D, Vec3d.ZERO, new Vec3d(0.0D, 5.0D, 1.0D), 120.0D, 60.0D));
    }
}
