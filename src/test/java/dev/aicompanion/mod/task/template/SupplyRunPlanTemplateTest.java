package dev.aicompanion.mod.task.template;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class SupplyRunPlanTemplateTest {
    @Test
    void testSupplyRunCreated() {
        assertEquals(3, new SupplyRunPlanTemplate().createSupplyRun(BlockPos.ORIGIN, List.of("cobblestone"), null).nodes().size());
    }
}
