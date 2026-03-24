package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class AutoRestockerTest {
    @Test
    void testTorchRestocked() {
        InventoryController inventory = Mockito.mock(InventoryController.class);
        Mockito.when(inventory.countMatchingTarget("torch")).thenReturn(6);
        CompanionEntity companion = Mockito.mock(CompanionEntity.class);
        Mockito.when(companion.getInventoryController()).thenReturn(inventory);

        AutoRestocker.RestockPlan plan = new AutoRestocker().planRestock(companion, BlockPos.ORIGIN, List.of("torch"));

        assertEquals(10, plan.requests().get("torch"));
        assertEquals(10, plan.totalRequested());
    }
}
