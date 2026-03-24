package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class UtilityBoatNavigationTest {
    @Test
    void testPlanBoatRoute() {
        UtilityBoatNavigation navigation = new UtilityBoatNavigation();
        assertEquals("utility:boat:from=0,0,0:to=16,0,8:distance=24:speed=8", navigation.planBoatRoute(BlockPos.ORIGIN, new BlockPos(16, 0, 8), null));
    }
}
