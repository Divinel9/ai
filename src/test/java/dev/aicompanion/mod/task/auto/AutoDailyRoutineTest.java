package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.learning.LearningSystemManager;
import net.minecraft.nbt.NbtCompound;
import java.util.UUID;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class AutoDailyRoutineTest {
    @Test
    void testRoutineHasFourPhases() {
        AutoDailyRoutine.DailyPlan plan = new AutoDailyRoutine().generateRoutine(null, null, 0L);

        assertEquals(4, plan.phases().size());
        assertEquals("work", plan.phases().getFirst().action());
    }

    @Test
    void ownerOfflineUsesSafeModeRoutine() {
        AutoDailyRoutine routine = new AutoDailyRoutine();
        CompanionEntity companion = Mockito.mock(CompanionEntity.class);
        ServerWorld world = Mockito.mock(ServerWorld.class);
        Mockito.when(companion.getOwnerUuid()).thenReturn(UUID.randomUUID());
        Mockito.when(companion.getOwnerPlayer()).thenReturn(null);

        AutoDailyRoutine.DailyPlan plan = routine.generateRoutine(companion, world, 24000L);

        assertEquals(3, plan.phases().size());
        assertEquals("wait", plan.phases().getFirst().action());
        assertTrue(plan.statusCode().contains("offline_safe"));
        assertEquals(0, routine.autonomyLevelForOwnerState(companion, world));
    }

    @Test
    void phaseDetectionMatchesMasterplanBoundaries() {
        AutoDailyRoutine routine = new AutoDailyRoutine();

        assertEquals(AutoDailyRoutine.Phase.DAWN, routine.getCurrentPhase(0L));
        assertEquals(AutoDailyRoutine.Phase.DAY, routine.getCurrentPhase(6000L));
        assertEquals(AutoDailyRoutine.Phase.DUSK, routine.getCurrentPhase(12000L));
        assertEquals(AutoDailyRoutine.Phase.NIGHT, routine.getCurrentPhase(13000L));
        assertEquals(AutoDailyRoutine.Phase.DAWN, routine.getCurrentPhase(24000L));
    }

    @Test
    void routineStateRoundTripsThroughNbt() {
        AutoDailyRoutine routine = new AutoDailyRoutine();
        NbtCompound nbt = new NbtCompound();

        routine.writeNbt(nbt);

        AutoDailyRoutine restored = new AutoDailyRoutine();
        restored.readNbt(nbt);

        assertEquals("", restored.activeStatusCode());
        assertEquals(AutoDailyRoutine.Activity.NONE, restored.activeActivity());
        assertEquals(AutoDailyRoutine.Phase.DAWN, restored.getCurrentPhase(0L));
    }

    @Test
    void learnedNightRiskPullsReturnWarningEarlier() {
        AutoDailyRoutine routine = new AutoDailyRoutine();
        LearningSystemManager manager = new LearningSystemManager();
        manager.engine().recordDeathExperience("creeper_explosion", BlockPos.ORIGIN, "iron", "fight_creeper", 8, 18000L);
        CompanionEntity companion = Mockito.mock(CompanionEntity.class);
        Mockito.when(companion.getLearningSystemManager()).thenReturn(manager);

        assertEquals(0L, routine.learnedReturnLeadTicks(null, 18000L));
        assertTrue(routine.learnedReturnLeadTicks(companion, 18000L) > 0L);
    }
}
