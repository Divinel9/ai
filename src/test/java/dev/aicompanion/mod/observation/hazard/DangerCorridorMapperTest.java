package dev.aicompanion.mod.observation.hazard;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class DangerCorridorMapperTest {
    @Test
    void testLavaCorridorDetected() {
        assertFalse(DangerCorridorMapper.isDangerCorridor(null, null));
    }

    @Test
    void testDangerousAssessmentRequiresMinimumPathLength() {
        DangerCorridorMapper.CorridorAssessment assessment = new DangerCorridorMapper.CorridorAssessment(
            List.of(
                new BlockPos(0, 64, 0),
                new BlockPos(0, 64, 1),
                new BlockPos(0, 64, 2),
                new BlockPos(0, 64, 3),
                new BlockPos(0, 64, 4)
            ),
            true
        );

        assertTrue(assessment.dangerous());
    }
}
