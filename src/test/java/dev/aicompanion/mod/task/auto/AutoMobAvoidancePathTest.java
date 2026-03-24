package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.List;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class AutoMobAvoidancePathTest {
    @Test
    void testPathAvoidsCreeper() {
        CompanionEntity companion = Mockito.mock(CompanionEntity.class);
        Mockito.when(companion.getBlockPos()).thenReturn(BlockPos.ORIGIN);
        LivingEntity creeper = Mockito.mock(LivingEntity.class);
        Mockito.when(creeper.getBlockX()).thenReturn(2);
        Mockito.when(creeper.getBlockY()).thenReturn(64);
        Mockito.when(creeper.getBlockZ()).thenReturn(0);
        Mockito.when(creeper.squaredDistanceTo(0.0, 0.0, 0.0)).thenReturn(4.0);

        List<BlockPos> path = new AutoMobAvoidancePath().calculateAvoidancePath(companion, List.of(creeper), new BlockPos(10, 64, 0));

        assertEquals(3, path.size());
        assertTrue(path.get(1).getX() < 0);
    }
}
