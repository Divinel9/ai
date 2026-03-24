package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import dev.aicompanion.mod.combat.strategy.EvasionStrategy;
import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class EvasionStrategyTest {
    @Test void testZigzag() {
        List<BlockPos> path = new EvasionStrategy().getZigzagPath(new BlockPos(0, 64, 0), new BlockPos(10, 64, 0));
        assertEquals(3, path.size());
        assertNotEquals(new BlockPos(5, 64, 0), path.get(1));
    }
}
