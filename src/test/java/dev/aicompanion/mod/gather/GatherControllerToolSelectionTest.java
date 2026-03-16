package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class GatherControllerToolSelectionTest {
    @Test
    void selectsExpectedToolForResourceQuery() {
        assertEquals("axe", GatherController.requiredToolForResourceQuery("wood"));
        assertEquals("pickaxe", GatherController.requiredToolForResourceQuery("coal"));
        assertEquals("pickaxe", GatherController.requiredToolForResourceQuery("utility"));
        assertEquals("shovel", GatherController.requiredToolForResourceQuery("sand"));
        assertEquals("", GatherController.requiredToolForResourceQuery("food"));
    }

    @Test
    void recognizesSuitableHeldTools() {
        assertTrue(GatherController.isHeldToolNameSuitable("pickaxe", "pickaxe"));
        assertTrue(GatherController.isHeldToolNameSuitable("axe", "axe"));
        assertTrue(GatherController.isHeldToolNameSuitable("shovel", "shovel"));
        assertFalse(GatherController.isHeldToolNameSuitable("axe", "pickaxe"));
        assertFalse(GatherController.isHeldToolNameSuitable("shield", "axe"));
    }
}
