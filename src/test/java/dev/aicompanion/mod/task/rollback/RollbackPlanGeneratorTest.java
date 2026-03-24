package dev.aicompanion.mod.task.rollback;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class RollbackPlanGeneratorTest {
    @Test
    void testBuildRollback() {
        CompanionTask task = new CompanionTask("BUILD_STRUCTURE", "build_wall", "test", new JsonObject(), 0L, "");
        RollbackPlanGenerator.RollbackPlan plan = new RollbackPlanGenerator().generateRollback(task, List.of(BlockPos.ORIGIN, new BlockPos(1, 0, 0)));
        assertEquals(2, plan.blockCount());
    }
}
