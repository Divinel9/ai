package dev.aicompanion.mod.task.condition;

import dev.aicompanion.mod.task.CompanionTask;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ConditionalTaskRunner {
    private final Map<String, TaskCondition> conditions = new LinkedHashMap<>();

    public enum TaskCondition {
        DAYTIME_ONLY,
        NIGHTTIME_ONLY,
        CLEAR_WEATHER,
        HAS_ITEM,
        HEALTH_ABOVE
    }

    public void addCondition(CompanionTask task, TaskCondition condition) {
        if (task == null || condition == null) {
            return;
        }
        this.conditions.put(task.id(), condition);
    }

    public boolean isRunnable(CompanionTask task, long timeOfDay, boolean clearWeather, boolean hasItem, boolean healthAbove) {
        if (task == null) {
            return false;
        }
        TaskCondition condition = this.conditions.get(task.id());
        if (condition == null) {
            return true;
        }
        long normalized = Math.floorMod(timeOfDay, 24000L);
        return switch (condition) {
            case DAYTIME_ONLY -> normalized < 13000L;
            case NIGHTTIME_ONLY -> normalized >= 13000L;
            case CLEAR_WEATHER -> clearWeather;
            case HAS_ITEM -> hasItem;
            case HEALTH_ABOVE -> healthAbove;
        };
    }
}
