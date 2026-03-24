package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.List;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class AutoCombatPracticeTest {
    @Test
    void testPracticePlanCreated() {
        CompanionEntity companion = Mockito.mock(CompanionEntity.class);
        ServerWorld world = Mockito.mock(ServerWorld.class);
        AnimalEntity animal = Mockito.mock(AnimalEntity.class);
        Mockito.when(companion.isInCombat()).thenReturn(false);
        Mockito.when(companion.getBlockPos()).thenReturn(BlockPos.ORIGIN);
        Mockito.when(animal.getBlockPos()).thenReturn(new BlockPos(2, 0, 0));
        Mockito.when(world.getEntitiesByClass(Mockito.eq(AnimalEntity.class), Mockito.any(Box.class), Mockito.any())).thenReturn(List.of(animal));

        AutoCombatPractice.PracticePlan plan = new AutoCombatPractice().planPractice(companion, world).orElseThrow();

        assertEquals(new BlockPos(2, 0, 0), plan.targetPos());
    }
}
