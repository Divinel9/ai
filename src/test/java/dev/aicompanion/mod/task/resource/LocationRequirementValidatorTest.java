package dev.aicompanion.mod.task.resource;

import static org.junit.jupiter.api.Assertions.assertFalse;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class LocationRequirementValidatorTest {
    @Test
    void testUnreachableLocationFails() {
        JsonObject params = new JsonObject();
        params.addProperty("x", 500);
        params.addProperty("y", 64);
        params.addProperty("z", 500);
        CompanionTask task = new CompanionTask("MOVE_TO", "move", "test", params, 0L, "");
        assertFalse(new LocationRequirementValidator().validateLocation(task, BlockPos.ORIGIN, null));
    }
}
