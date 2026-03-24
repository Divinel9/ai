package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.combat.strategy.EnvironmentCombat;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class EnvironmentCombatTest {
    @Test void testEnvironmentUse() {
        EnvironmentCombat combat = new EnvironmentCombat();
        assertEquals("cliff", combat.useEnvironment(new BlockPos(0, 70, 0), null));
        assertEquals("water", combat.useEnvironment(new BlockPos(0, 60, 0), null));
        assertEquals("barrier", combat.useEnvironment(new BlockPos(0, 64, 0), new EnvironmentCombat.EnvironmentHints(true, 12)));
        assertEquals("light", combat.useEnvironment(new BlockPos(0, 64, 0), new EnvironmentCombat.EnvironmentHints(false, 4)));
        assertEquals("cover", combat.useEnvironment(new BlockPos(0, 64, 0), new EnvironmentCombat.EnvironmentHints(false, 12)));
    }

    @Test
    void testBarrierAndTorchHelpers() {
        EnvironmentCombat combat = new EnvironmentCombat();
        assertTrue(combat.shouldUseBarrierCover(true, false));
        assertTrue(combat.shouldPlaceTorch(4));
    }
}
