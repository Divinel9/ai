package dev.aicompanion.mod.task.auto;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.server.world.ServerWorld;

public final class ProactiveSuggestionScorer {
    public static final double SUGGESTION_THRESHOLD = 0.6D;
    private static final double USEFULNESS_WEIGHT = 0.4D;
    private static final double TIMELINESS_WEIGHT = 0.3D;
    private static final double FEASIBILITY_WEIGHT = 0.3D;

    public double scoreSuggestion(SuggestionType type, CompanionEntity companion, ServerWorld world) {
        if (type == null) {
            return 0.0D;
        }
        double usefulness = switch (type) {
            case HARVEST -> 0.80D;
            case REPAIR -> 0.72D;
            case LIGHTING -> 0.68D;
            case CLEANUP -> 0.58D;
            case PATROL -> 0.60D;
            case TRADE -> 0.62D;
        };
        double timeliness = world != null && !world.isRaining() && !world.isThundering() ? 0.85D : 0.45D;
        double feasibility = companion != null && companion.isFatigued() ? 0.35D : companion != null && companion.isIdle() ? 0.90D : 0.65D;
        return clamp((usefulness * USEFULNESS_WEIGHT) + (timeliness * TIMELINESS_WEIGHT) + (feasibility * FEASIBILITY_WEIGHT));
    }

    private static double clamp(double value) {
        return Math.max(0.0D, Math.min(1.0D, value));
    }

    public enum SuggestionType {
        HARVEST,
        REPAIR,
        LIGHTING,
        CLEANUP,
        PATROL,
        TRADE
    }
}
