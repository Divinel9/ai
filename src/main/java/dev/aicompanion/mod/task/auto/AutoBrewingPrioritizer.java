package dev.aicompanion.mod.task.auto;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Optional;
import net.minecraft.server.world.ServerWorld;

public final class AutoBrewingPrioritizer {
    public static final int BREW_CHECK_INTERVAL = 3000;
    private static final int HEALING_HEALTH_THRESHOLD = 8;

    public Optional<BrewPlan> prioritizeBrew(CompanionEntity companion, ServerWorld world) {
        if (companion == null || world == null || companion.getInventoryController() == null) {
            return Optional.empty();
        }
        if (companion.getHealth() <= HEALING_HEALTH_THRESHOLD && companion.getInventoryController().countMatchingTarget("nether_wart") > 0) {
            return Optional.of(new BrewPlan("healing", 2, "health_low"));
        }
        if (world.isRaining() && companion.getInventoryController().countMatchingTarget("pufferfish") > 0) {
            return Optional.of(new BrewPlan("water_breathing", 1, "rain_explore"));
        }
        return Optional.empty();
    }

    public record BrewPlan(String potionId, int batchCount, String reason) {
        public BrewPlan {
            potionId = potionId == null ? "" : potionId;
            batchCount = Math.max(0, batchCount);
            reason = reason == null ? "" : reason;
        }
    }
}
