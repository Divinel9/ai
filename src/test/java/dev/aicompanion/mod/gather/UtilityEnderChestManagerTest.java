package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class UtilityEnderChestManagerTest {
    @Test
    void testSetPriorityItems() {
        UtilityEnderChestManager manager = new UtilityEnderChestManager();

        manager.setPriorityItems(List.of("diamond", "netherite_ingot"));

        assertTrue(manager.shouldStoreInEnderChest("diamond"));
        assertEquals("utility:ender_priority:item=diamond:store=true", manager.emitPriorityCode("diamond"));
    }
}
