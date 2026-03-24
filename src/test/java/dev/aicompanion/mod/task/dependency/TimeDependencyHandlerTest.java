package dev.aicompanion.mod.task.dependency;

import static org.junit.jupiter.api.Assertions.assertFalse;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import net.minecraft.server.world.ServerWorld;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class TimeDependencyHandlerTest {
    @Test
    void testNightBlocksMining() {
        CompanionTask task = new CompanionTask("MINE_ORE", "mine", "test", new JsonObject(), 0L, "");
        ServerWorld world = Mockito.mock(ServerWorld.class);
        Mockito.when(world.getTimeOfDay()).thenReturn(16000L);

        assertFalse(new TimeDependencyHandler().isTimeSuitable(task, world));
    }
}
