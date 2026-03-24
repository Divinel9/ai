package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class AutoTrapAvoiderTest {
    @Test
    void testTrapAvoided() {
        assertTrue(new AutoTrapAvoider().isNearKnownTrap(BlockPos.ORIGIN, List.of(new BlockPos(3, 0, 0)), 5));
    }
}
