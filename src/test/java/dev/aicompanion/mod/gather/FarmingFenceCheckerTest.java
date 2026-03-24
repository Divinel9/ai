package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class FarmingFenceCheckerTest {
    @Test
    void testValidateFenceIntegrity() {
        FarmingFenceChecker checker = new FarmingFenceChecker();
        FarmingTaskController.FieldBounds field = new FarmingTaskController.FieldBounds(new BlockPos(0, 64, 0), new BlockPos(2, 64, 2), 9);

        assertEquals(2, checker.countMissingSides(field, Set.of(
            new BlockPos(0, 64, -1),
            new BlockPos(2, 64, 3)
        )));
    }
}
