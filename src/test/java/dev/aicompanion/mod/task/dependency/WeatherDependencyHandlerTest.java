package dev.aicompanion.mod.task.dependency;

import static org.junit.jupiter.api.Assertions.assertFalse;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import net.minecraft.server.world.ServerWorld;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class WeatherDependencyHandlerTest {
    @Test
    void testRainBlocksBuilding() {
        CompanionTask task = new CompanionTask("BUILD_STRUCTURE", "build", "test", new JsonObject(), 0L, "");
        ServerWorld world = Mockito.mock(ServerWorld.class);
        Mockito.when(world.isRaining()).thenReturn(true);
        Mockito.when(world.isThundering()).thenReturn(false);

        assertFalse(new WeatherDependencyHandler().isWeatherSuitable(task, world));
    }
}
