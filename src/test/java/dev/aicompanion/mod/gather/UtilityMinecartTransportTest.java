package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class UtilityMinecartTransportTest {
    @Test
    void testPlanMinecartRoute() {
        UtilityMinecartTransport transport = new UtilityMinecartTransport();
        assertEquals("utility:minecart:from=0,0,0:to=20,64,0:waypoints=1:powered=8", transport.planMinecartRoute(BlockPos.ORIGIN, new BlockPos(20, 64, 0), List.of(new BlockPos(10, 64, 0))));
    }
}
