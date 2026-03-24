package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class UtilityFurnaceSelectorTest {
    @Test
    void testSelectFurnaceType() {
        UtilityFurnaceSelector selector = new UtilityFurnaceSelector();

        assertEquals("utility:furnace_select:item=iron_ore:type=blast_furnace:count=32", selector.selectFurnaceType("iron_ore", 32));
    }

    @Test
    void testIsFoodItem() {
        UtilityFurnaceSelector selector = new UtilityFurnaceSelector();

        assertTrue(selector.isFoodItem("cooked_beef"));
    }
}
