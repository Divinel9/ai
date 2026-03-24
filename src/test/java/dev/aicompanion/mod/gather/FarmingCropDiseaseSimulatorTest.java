package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class FarmingCropDiseaseSimulatorTest {
    @Test
    void testSimulateDisease() {
        FarmingCropDiseaseSimulator simulator = new FarmingCropDiseaseSimulator();
        FarmingCropDiseaseSimulator.DiseaseRisk risk = simulator.simulateDisease("wheat", 64, 0.9D);

        assertEquals("wheat", risk.cropType());
        assertTrue(risk.probability() > FarmingCropDiseaseSimulator.DISEASE_BASE_PROBABILITY);
        assertEquals("farm:disease:crop=wheat:probability=0.09:loss=1", simulator.emitCode(risk));
    }
}
