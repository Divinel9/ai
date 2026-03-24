package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import dev.aicompanion.mod.task.CompanionTaskQueue;
import net.minecraft.server.world.ServerWorld;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class IdleCreativeBuildTriggerTest {
    @Test
    void testFlowerGardenSuggested() {
        InventoryController inventory = Mockito.mock(InventoryController.class);
        Mockito.when(inventory.countMatchingTarget("flower")).thenReturn(6);
        CompanionTaskQueue queue = Mockito.mock(CompanionTaskQueue.class);
        Mockito.when(queue.size()).thenReturn(0);
        CompanionEntity companion = Mockito.mock(CompanionEntity.class);
        Mockito.when(companion.isIdle()).thenReturn(true);
        Mockito.when(companion.getInventoryController()).thenReturn(inventory);
        Mockito.when(companion.getTaskQueue()).thenReturn(queue);
        ServerWorld world = Mockito.mock(ServerWorld.class);
        Mockito.when(world.getTime()).thenReturn(1400L);

        assertEquals("flower_garden", new IdleCreativeBuildTrigger().suggestIdleBuild(companion, world).orElseThrow().id());
    }
}
