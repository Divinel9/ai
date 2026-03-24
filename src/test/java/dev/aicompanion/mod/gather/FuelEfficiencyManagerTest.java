package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class FuelEfficiencyManagerTest {

    @Test
    void testOptimalFuelSelection() {
        FuelEfficiencyManager manager = new FuelEfficiencyManager();

        assertEquals(
            "gather:fuel:item=coal:smelt=12:waste=4",
            manager.selectOptimalFuel(Map.of("coal", 2, "oak_planks", 20), 12)
        );
    }
}
