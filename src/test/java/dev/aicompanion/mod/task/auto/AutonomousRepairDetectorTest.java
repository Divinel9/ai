package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class AutonomousRepairDetectorTest {
    @Test
    void testBrokenFenceDetected() {
        AutonomousRepairDetector detector = new AutonomousRepairDetector();
        List<AutonomousRepairDetector.RepairTarget> targets = detector.detectRepairTargets(List.of(
            new AutonomousRepairDetector.RepairObservation(BlockPos.ORIGIN, "oak_fence", true, 0)
        ));

        assertEquals("fence", targets.getFirst().kind());
    }
}
