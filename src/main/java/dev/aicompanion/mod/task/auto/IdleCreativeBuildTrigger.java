package dev.aicompanion.mod.task.auto;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Optional;
import net.minecraft.server.world.ServerWorld;

public final class IdleCreativeBuildTrigger {
    public static final long IDLE_BUILD_MIN_TICKS = 1200L;
    private static final int GARDEN_FLOWER_REQUIREMENT = 4;
    private static final int PATH_REQUIREMENT = 8;

    public Optional<BuildIdea> suggestIdleBuild(CompanionEntity companion, ServerWorld world) {
        if (companion == null || world == null || !companion.isIdle() || companion.getTaskQueue().size() > 0) {
            return Optional.empty();
        }
        if (world.getTime() < IDLE_BUILD_MIN_TICKS || companion.getInventoryController() == null) {
            return Optional.empty();
        }
        if (companion.getInventoryController().countMatchingTarget("flower") >= GARDEN_FLOWER_REQUIREMENT) {
            return Optional.of(new BuildIdea("flower_garden", "build:idea:flower_garden", 0.78f));
        }
        if (companion.getInventoryController().countMatchingTarget("cobblestone") >= PATH_REQUIREMENT) {
            return Optional.of(new BuildIdea("stone_path", "build:idea:stone_path", 0.64f));
        }
        return Optional.empty();
    }

    public record BuildIdea(String id, String statusCode, float confidence) {
        public BuildIdea {
            id = id == null || id.isBlank() ? "idle_build" : id;
            statusCode = statusCode == null || statusCode.isBlank() ? "build:idea:idle" : statusCode;
            confidence = Math.max(0.0f, Math.min(1.0f, confidence));
        }
    }
}
