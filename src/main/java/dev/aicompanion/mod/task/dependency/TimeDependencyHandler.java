package dev.aicompanion.mod.task.dependency;

import dev.aicompanion.mod.task.CompanionTask;
import java.util.Locale;
import net.minecraft.server.world.ServerWorld;

public final class TimeDependencyHandler {
    public static final long DAYTIME_START_TICK = 0L;
    private static final long NIGHTTIME_START_TICK = 13000L;
    private static final long DAY_LENGTH_TICKS = 24000L;
    private static final String ANY_TIME = "any";
    private static final String DAY_TIME = "day";
    private static final String NIGHT_TIME = "night";

    public boolean isTimeSuitable(CompanionTask task, ServerWorld world) {
        if (task == null) {
            return false;
        }
        String requiredTime = resolveRequiredTime(task);
        if (ANY_TIME.equals(requiredTime)) {
            return true;
        }
        if (world == null) {
            return false;
        }
        long timeOfDay = Math.floorMod(world.getTimeOfDay(), DAY_LENGTH_TICKS);
        return switch (requiredTime) {
            case DAY_TIME -> timeOfDay >= DAYTIME_START_TICK && timeOfDay < NIGHTTIME_START_TICK;
            case NIGHT_TIME -> timeOfDay >= NIGHTTIME_START_TICK;
            default -> true;
        };
    }

    private static String resolveRequiredTime(CompanionTask task) {
        if (!ANY_TIME.equals(task.timeCondition())) {
            return task.timeCondition();
        }
        String actionId = task.actionId().toLowerCase(Locale.ROOT);
        if (actionId.contains("mine") || actionId.contains("dig")) {
            return DAY_TIME;
        }
        if (actionId.contains("sleep") || actionId.contains("patrol")) {
            return NIGHT_TIME;
        }
        return ANY_TIME;
    }
}
