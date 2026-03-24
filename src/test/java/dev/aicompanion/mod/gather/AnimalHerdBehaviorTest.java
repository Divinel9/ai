package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class AnimalHerdBehaviorTest {
    @Test
    void testSimulateHerdMovement() {
        AnimalHerdBehavior behavior = new AnimalHerdBehavior();

        List<BlockPos> moved = behavior.simulateHerdMovement(List.of(new BlockPos(20, 64, 0), new BlockPos(0, 64, 20)), new BlockPos(0, 64, 0));

        assertEquals(new BlockPos(8, 64, 0), moved.getFirst());
        assertEquals(new BlockPos(0, 64, 8), moved.get(1));
    }
}
