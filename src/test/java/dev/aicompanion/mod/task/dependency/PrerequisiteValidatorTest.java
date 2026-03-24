package dev.aicompanion.mod.task.dependency;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import dev.aicompanion.mod.task.CompanionTask;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class PrerequisiteValidatorTest {
    @Test
    void testMissingToolDetected() {
        JsonObject params = new JsonObject();
        params.addProperty("required_tool", "pickaxe");
        CompanionTask task = new CompanionTask("MINE_ORE", "mine", "test", params, 0L, "");
        CompanionEntity companion = Mockito.mock(CompanionEntity.class);
        Mockito.when(companion.getInventoryController()).thenReturn(Mockito.mock(InventoryController.class));

        List<String> missing = new PrerequisiteValidator().validatePrerequisites(task, companion);

        assertEquals("tool:pickaxe", missing.getFirst());
    }
}
