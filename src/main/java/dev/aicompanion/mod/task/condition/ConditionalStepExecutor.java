package dev.aicompanion.mod.task.condition;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.server.world.ServerWorld;

public final class ConditionalStepExecutor {
    public static final int CONDITION_EVAL_TIMEOUT_TICKS = 10;

    public boolean shouldExecute(PlanCondition condition, CompanionEntity companion, ServerWorld world) {
        if (condition == null) {
            return true;
        }
        return switch (condition.type()) {
            case ANY -> true;
            case CLEAR_WEATHER -> world == null || (!world.isRaining() && !world.isThundering());
            case RAINING -> world != null && world.isRaining();
            case DAYTIME -> world == null || world.getTimeOfDay() % 24000L < 13000L;
            case NIGHTTIME -> world != null && world.getTimeOfDay() % 24000L >= 13000L;
            case HEALTHY -> companion != null && companion.getHealth() >= companion.getMaxHealth() * 0.5F;
        };
    }

    public record PlanCondition(ConditionType type) {
        public PlanCondition {
            type = type == null ? ConditionType.ANY : type;
        }
    }

    public enum ConditionType {
        ANY,
        CLEAR_WEATHER,
        RAINING,
        DAYTIME,
        NIGHTTIME,
        HEALTHY
    }
}
