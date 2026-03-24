package dev.aicompanion.mod.observation.player;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

final class EntityMovementAnalyzerTest {
    @Test
    void testApproachingPatternDetected() {
        EntityMovementAnalyzer.MovementPattern pattern = EntityMovementAnalyzer.analyzeMovement(
            List.of(
                new Vec3d(0.0D, 0.0D, 0.0D),
                new Vec3d(1.0D, 0.0D, 0.0D),
                new Vec3d(2.0D, 0.0D, 0.0D)
            )
        );
        assertEquals(EntityMovementAnalyzer.MovementType.APPROACHING, pattern.type());
    }
}
