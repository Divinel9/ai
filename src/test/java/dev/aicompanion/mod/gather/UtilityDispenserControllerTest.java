package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class UtilityDispenserControllerTest {
    @Test
    void testPlanDispenserUsage() {
        UtilityDispenserController controller = new UtilityDispenserController();
        assertEquals("utility:dispenser_plan:pos=1,64,1:item=arrow:slots=9", controller.planDispenserUsage(new BlockPos(1, 64, 1), "arrow"));
    }
}
