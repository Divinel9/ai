package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class FarmingAdvancedCompostTest {
    @Test
    void testProcessCompost() {
        FarmingAdvancedCompost compost = new FarmingAdvancedCompost();

        double efficiency = compost.processCompost(List.of("wheat", "carrot", "hay_block"));

        assertTrue(efficiency > 0.9D);
        assertEquals(2, compost.getCompostOutput(6));
    }
}
