package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.List;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class AutoDropGathererTest {
    @Test
    void testDroppedSwordGathered() {
        CompanionEntity companion = Mockito.mock(CompanionEntity.class);
        ServerWorld world = Mockito.mock(ServerWorld.class);
        ItemEntity sword = Mockito.mock(ItemEntity.class);
        Mockito.when(companion.getWorld()).thenReturn(world);
        Mockito.when(companion.getBlockPos()).thenReturn(BlockPos.ORIGIN);
        Mockito.when(sword.getStack()).thenReturn(new ItemStack(Items.IRON_SWORD));
        Mockito.when(sword.getBlockPos()).thenReturn(new BlockPos(1, 0, 0));
        Mockito.when(world.getEntitiesByClass(Mockito.eq(ItemEntity.class), Mockito.any(Box.class), Mockito.any())).thenReturn(List.of(sword));

        List<ItemEntity> drops = new AutoDropGatherer().findNearbyDrops(companion, 8);

        assertEquals(1, drops.size());
    }
}
