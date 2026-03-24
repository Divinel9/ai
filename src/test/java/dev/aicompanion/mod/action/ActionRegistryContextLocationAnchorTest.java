package dev.aicompanion.mod.action;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class ActionRegistryContextLocationAnchorTest {
    @Test
    void prefersResolvedContextLocationOverFallback() {
        BlockPos resolved = new BlockPos(12, 70, -3);
        BlockPos fallback = new BlockPos(0, 64, 0);

        assertEquals(resolved, ActionRegistry.chooseResolvedAnchor(resolved, fallback));
    }

    @Test
    void fallsBackWhenContextResolverReturnsNull() {
        BlockPos fallback = new BlockPos(4, 65, 9);

        assertEquals(fallback, ActionRegistry.chooseResolvedAnchor(null, fallback));
        assertNull(ActionRegistry.chooseResolvedAnchor(null, null));
    }
}
