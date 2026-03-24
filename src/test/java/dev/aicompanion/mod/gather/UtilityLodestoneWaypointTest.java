package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class UtilityLodestoneWaypointTest {
    @Test
    void testRegisterWaypoint() {
        UtilityLodestoneWaypoint waypoint = new UtilityLodestoneWaypoint();

        waypoint.registerWaypoint("village", new BlockPos(30, 64, -10));
        assertEquals("utility:lodestone:waypoint=village:pos=30,64,-10", waypoint.navigateTo("village"));
    }
}
