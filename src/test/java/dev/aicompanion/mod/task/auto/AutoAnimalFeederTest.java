package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.task.auto.AutoAnimalFeeder.AnimalFeedAction;
import java.util.List;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class AutoAnimalFeederTest {
    @Test
    void testHungryCowDetected() {
        ServerWorld world = Mockito.mock(ServerWorld.class);
        CowEntity cow = Mockito.mock(CowEntity.class);
        Mockito.when(cow.isAlive()).thenReturn(true);
        Mockito.when(cow.getBreedingAge()).thenReturn(0);
        Mockito.when(cow.isInLove()).thenReturn(false);
        Mockito.when(cow.getBlockPos()).thenReturn(BlockPos.ORIGIN);
        Mockito.doReturn(EntityType.COW).when(cow).getType();
        Mockito.when(world.getEntitiesByClass(Mockito.eq(net.minecraft.entity.passive.AnimalEntity.class), Mockito.any(Box.class), Mockito.any()))
            .thenReturn(List.of(cow));

        List<AnimalFeedAction> actions = new AutoAnimalFeeder().planFeeding(world, BlockPos.ORIGIN, 4);
        assertEquals(1, actions.size());
    }
}
