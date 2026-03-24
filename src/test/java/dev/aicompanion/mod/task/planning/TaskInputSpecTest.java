package dev.aicompanion.mod.task.planning;

import static org.junit.jupiter.api.Assertions.assertFalse;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import dev.aicompanion.mod.task.CompanionTask;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class TaskInputSpecTest {
    @Test
    void testMissingInputDetected() {
        JsonObject params = new JsonObject();
        params.addProperty("input_item", "torch");
        params.addProperty("input_count", 8);
        CompanionTask task = new CompanionTask("MINE_ORE", "mine", "test", params, 0L, "");
        InventoryController inventory = Mockito.mock(InventoryController.class);
        Mockito.when(inventory.countMatchingTarget("torch")).thenReturn(2);
        CompanionEntity companion = Mockito.mock(CompanionEntity.class);
        Mockito.when(companion.getInventoryController()).thenReturn(inventory);

        assertFalse(new TaskInputSpec().validateInput(task, companion));
    }
}
