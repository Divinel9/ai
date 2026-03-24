package dev.aicompanion.mod.observation.threat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class PhantomSpawnRiskCalculatorTest {
    @Test
    void testThreeNightsHighRisk() {
        double risk = PhantomSpawnRiskCalculator.calculatePhantomRisk(PhantomSpawnRiskCalculator.PHANTOM_INSOMNIA_THRESHOLD, true);
        assertTrue(risk >= 0.9D);
    }

    @Test
    void assessmentIncludesNightExposureAndCover() {
        PhantomSpawnRiskCalculator calculator = new PhantomSpawnRiskCalculator();
        PhantomSpawnRiskCalculator.PhantomRiskAssessment assessment =
            calculator.assessThreat(PhantomSpawnRiskCalculator.PHANTOM_INSOMNIA_THRESHOLD, true, 16, true);

        assertEquals(100, assessment.severity());
        assertEquals(
            "observation:phantom_risk:level=danger:severity=100:cover=16:sky=true:retreat=none:path_len=0:path_score=0.0",
            calculator.emitRiskCode(assessment)
        );
        assertEquals(
            "observation:phantom_risk:level=danger:severity=100:cover=16:sky=true:retreat=4,70,4:path_len=6:path_score=88.0",
            calculator.emitRiskCode(assessment, new BlockPos(4, 70, 4), 6, 88.0D)
        );
    }
}
