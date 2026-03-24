package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class UtilityArmorStandDisplayTest {
    @Test
    void testPlanDisplay() {
        UtilityArmorStandDisplay display = new UtilityArmorStandDisplay();
        assertEquals("utility:armor_display:stands=2:first=iron_set:slots=6", display.planDisplay(List.of("iron_set", "diamond_set"), 2));
    }
}
