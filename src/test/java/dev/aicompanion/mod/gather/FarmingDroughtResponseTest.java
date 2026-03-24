package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class FarmingDroughtResponseTest {
    @Test
    void testRespondToDrought() {
        FarmingDroughtResponse response = new FarmingDroughtResponse();

        String plan = response.respondToDrought(new BlockPos(4, 64, 4), 1);

        assertEquals("farm:drought:field=4,64,4:action=deliver_water", plan);
    }
}
