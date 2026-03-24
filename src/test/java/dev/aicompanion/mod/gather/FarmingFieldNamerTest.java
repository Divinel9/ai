package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class FarmingFieldNamerTest {
    @Test
    void testAssignAndGetName() {
        FarmingFieldNamer namer = new FarmingFieldNamer();

        namer.assignName("field-a", "Main Wheat");

        assertTrue(namer.getNamedField("main wheat").isPresent());
        assertEquals("field-a", namer.getNamedField("Main Wheat").orElseThrow());
    }
}
