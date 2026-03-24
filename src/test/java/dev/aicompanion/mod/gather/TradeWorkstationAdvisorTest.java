package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class TradeWorkstationAdvisorTest {
    @Test
    void testAdviseWorkstationPlacement() {
        TradeWorkstationAdvisor advisor = new TradeWorkstationAdvisor();

        assertEquals(
            "trade:workstation:profession=farmer:pos=1,64,0:radius=48",
            advisor.emitCode(advisor.adviseWorkstationPlacement("farmer", new BlockPos(0, 64, 0)))
        );
    }
}
