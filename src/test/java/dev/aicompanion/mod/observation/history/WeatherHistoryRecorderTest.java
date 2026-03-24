package dev.aicompanion.mod.observation.history;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.server.world.ServerWorld;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class WeatherHistoryRecorderTest {
    @Test
    void testRainRecorded() {
        WeatherHistoryRecorder recorder = new WeatherHistoryRecorder();
        ServerWorld world = Mockito.mock(ServerWorld.class);
        Mockito.when(world.getTimeOfDay()).thenReturn(1200L);
        Mockito.when(world.isRaining()).thenReturn(true);
        Mockito.when(world.isThundering()).thenReturn(false);

        recorder.recordWeather(world);

        assertEquals("rain", recorder.getHistory(1).getFirst().weatherState());
    }
}
