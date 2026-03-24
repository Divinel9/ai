package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import net.minecraft.server.world.ServerWorld;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class AutoBrewingPrioritizerTest {
    @Test
    void testHealingPotionPrioritized() {
        InventoryController inventory = Mockito.mock(InventoryController.class);
        ServerWorld world = Mockito.mock(ServerWorld.class);
        CompanionEntity companion = Mockito.mock(CompanionEntity.class);
        Mockito.when(companion.getInventoryController()).thenReturn(inventory);
        Mockito.when(companion.getHealth()).thenReturn(6.0f);
        Mockito.when(inventory.countMatchingTarget("nether_wart")).thenReturn(3);

        AutoBrewingPrioritizer.BrewPlan plan = new AutoBrewingPrioritizer().prioritizeBrew(companion, world).orElseThrow();

        assertEquals("healing", plan.potionId());
    }
}
