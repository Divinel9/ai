package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class FarmingWeatherShelterTest {
    @Test
    void testFindShelter() {
        FarmingWeatherShelter shelter = new FarmingWeatherShelter();

        BlockPos result = shelter.findShelter(
            new BlockPos(0, 64, 0),
            List.of(new BlockPos(8, 64, 8), new BlockPos(1, 64, 2), new BlockPos(4, 64, 4))
        );

        assertEquals(new BlockPos(1, 64, 2), result);
    }
}
