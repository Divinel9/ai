package dev.aicompanion.mod.dialogue.context;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class PlayerHabitInferrer {
    public static final int HABIT_THRESHOLD = 3;
    private static final long HABIT_TIME_WINDOW = 1000L;
    private final Map<String, List<Long>> habitLog = new HashMap<>();

    public void recordHabit(String action, long timeOfDay) {
        if (action == null || action.isBlank()) {
            return;
        }
        this.habitLog.computeIfAbsent(action, ignored -> new ArrayList<>()).add(Math.floorMod(timeOfDay, 24000L));
    }

    public Optional<String> inferFromHabit(long currentTime) {
        long normalized = Math.floorMod(currentTime, 24000L);
        return this.habitLog.entrySet().stream()
            .filter(entry -> entry.getValue().size() >= HABIT_THRESHOLD)
            .filter(entry -> entry.getValue().stream().filter(time -> Math.abs(time - normalized) <= HABIT_TIME_WINDOW).count() >= HABIT_THRESHOLD)
            .map(Map.Entry::getKey)
            .findFirst();
    }
}
