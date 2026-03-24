package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class FarmingSoilRecoveryTest {
    @Test
    void testRecoveryTimer() {
        FarmingSoilRecovery recovery = new FarmingSoilRecovery();
        BlockPos pos = new BlockPos(1, 64, 1);

        recovery.startRecoveryTimer(pos, 100L);

        assertFalse(recovery.isRecovered(pos, 100L + FarmingSoilRecovery.SOIL_RECOVERY_TICKS - 1L));
        assertTrue(recovery.isRecovered(pos, 100L + FarmingSoilRecovery.SOIL_RECOVERY_TICKS));
    }
}
