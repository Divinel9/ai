package dev.aicompanion.mod.observation.history;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import net.minecraft.server.world.ServerWorld;

public final class WeatherHistoryRecorder {
    public static final int WEATHER_HISTORY_MAX_ENTRIES = 50;

    private final Deque<WeatherRecord> history = new ArrayDeque<>();

    public void recordWeather(ServerWorld world) {
        if (world == null) {
            return;
        }
        String state = world.isThundering() ? "thunder" : (world.isRaining() ? "rain" : "clear");
        this.history.addFirst(new WeatherRecord(world.getTimeOfDay(), state));
        while (this.history.size() > WEATHER_HISTORY_MAX_ENTRIES) {
            this.history.removeLast();
        }
    }

    public List<WeatherRecord> getHistory(int lastNEntries) {
        int limit = Math.max(0, lastNEntries);
        List<WeatherRecord> records = new ArrayList<>();
        int count = 0;
        for (WeatherRecord record : this.history) {
            if (count++ >= limit) {
                break;
            }
            records.add(record);
        }
        return List.copyOf(records);
    }

    public record WeatherRecord(long gameTick, String weatherState) {
        public WeatherRecord {
            gameTick = Math.max(0L, gameTick);
            weatherState = weatherState == null || weatherState.isBlank() ? "clear" : weatherState;
        }
    }
}
