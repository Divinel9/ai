package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class AnimalEggCollectionRouteTest {
    @Test
    void testPlanEggRoute() {
        AnimalEggCollectionRoute route = new AnimalEggCollectionRoute();

        List<BlockPos> planned = route.planEggRoute(
            List.of(new BlockPos(10, 64, 10), new BlockPos(2, 64, 2), new BlockPos(5, 64, 5)),
            new BlockPos(0, 64, 0)
        );

        assertEquals(new BlockPos(2, 64, 2), planned.get(0));
        assertEquals(new BlockPos(10, 64, 10), planned.get(2));
    }
}
