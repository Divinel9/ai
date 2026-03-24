package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class AutoDepositorTest {
    @Test
    void testOresDeposited() {
        InventoryController inventory = Mockito.mock(InventoryController.class);
        Mockito.when(inventory.countMatchingTarget("ore")).thenReturn(12);
        Mockito.when(inventory.countMatchingTarget("ingot")).thenReturn(0);
        Mockito.when(inventory.countMatchingTarget("cobblestone")).thenReturn(0);
        Mockito.when(inventory.countMatchingTarget("torch")).thenReturn(20);
        Mockito.when(inventory.countMatchingTarget("bread")).thenReturn(2);
        CompanionEntity companion = Mockito.mock(CompanionEntity.class);
        Mockito.when(companion.getInventoryController()).thenReturn(inventory);

        AutoDepositor.DepositPlan plan = new AutoDepositor().planDeposit(companion, BlockPos.ORIGIN);

        assertEquals(12, plan.deposits().get("ore"));
    }
}
