package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.server.world.ServerWorld;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class UtilityEnchantControllerTest {
    @Test
    void testOptimizeBookshelfPlacement() {
        UtilityEnchantController controller = new UtilityEnchantController();

        assertEquals("utility:enchant_setup:bookshelves=12:max=15", controller.emitBookshelfCode(controller.optimizeBookshelfPlacement(net.minecraft.util.math.BlockPos.ORIGIN, Mockito.mock(ServerWorld.class))));
    }
}
