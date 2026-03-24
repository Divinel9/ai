package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class UtilityAnvilControllerTest {
    @Test
    void testCalculateRepairCost() {
        UtilityAnvilController controller = new UtilityAnvilController();

        assertEquals(8, controller.calculateRepairCost("diamond_pickaxe", 240, 2));
    }
}
