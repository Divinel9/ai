package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class UtilityBellAlertTest {
    @Test
    void testRingBell() {
        UtilityBellAlert alert = new UtilityBellAlert();

        assertEquals("utility:bell:ring=4,64,4:reason=raid_warning", alert.ringBell(new BlockPos(4, 64, 4), "raid_warning"));
        assertEquals("utility:bell:range=16:center=4,64,4", alert.detectBellRange(new BlockPos(4, 64, 4), 16));
    }
}
