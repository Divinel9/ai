package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class ResourceDashboardTest {

    @Test
    void testDashboardGeneration() {
        ResourceDashboard dashboard = new ResourceDashboard();

        assertEquals(
            "resource.dashboard:stacks=2:items=8:chests=2:top=cobblestone",
            dashboard.generateDashboardData(
                List.of(new ItemStack(Items.COBBLESTONE, 5), new ItemStack(Items.DIAMOND, 3)),
                List.of(new BlockPos(1, 64, 1), new BlockPos(4, 64, 4))
            )
        );
    }
}
