package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class UtilityBedColorManagerTest {
    @Test
    void testAssignBedColor() {
        UtilityBedColorManager manager = new UtilityBedColorManager();
        manager.assignBedColor("Alex", "blue");
        assertEquals("utility:bed_color:player=alex:color=blue", manager.emitCode("Alex"));
    }
}
