package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class UtilityCartographyManagerTest {
    @Test
    void testPlanMapCreation() {
        UtilityCartographyManager manager = new UtilityCartographyManager();

        assertEquals(
            "utility:cartography:center=10,64,10:zoom=4:action=lock",
            manager.emitCode(manager.planMapCreation(new BlockPos(10, 64, 10), 4))
        );
    }
}
