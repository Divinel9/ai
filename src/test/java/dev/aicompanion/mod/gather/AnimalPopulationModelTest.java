package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class AnimalPopulationModelTest {
    @Test
    void testPredictPopulation() {
        AnimalPopulationModel model = new AnimalPopulationModel();

        int projected = model.predictPopulation(10, 3, 1, 12_000);

        assertTrue(projected > 10);
        assertEquals(15, projected);
    }
}
