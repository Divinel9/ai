package dev.aicompanion.mod.task;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.ai.CompanionPerceptionSnapshot;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.auto.AutoBuildTask;
import dev.aicompanion.mod.task.auto.AutoCombatTask;
import dev.aicompanion.mod.task.auto.AutoExploreTask;
import dev.aicompanion.mod.task.auto.AutoFarmTask;
import dev.aicompanion.mod.task.auto.AutoGatherTask;
import java.util.Optional;

public final class TaskSuggestionEngine {
    private final AutoExploreTask autoExploreTask = new AutoExploreTask();
    private final AutoGatherTask autoGatherTask = new AutoGatherTask();
    private final AutoBuildTask autoBuildTask = new AutoBuildTask();
    private final AutoCombatTask autoCombatTask = new AutoCombatTask();
    private final AutoFarmTask autoFarmTask = new AutoFarmTask();

    public Optional<CompanionTask> suggestIdleTask(CompanionEntity companion, long currentTick) {
        if (companion == null) {
            return Optional.empty();
        }
        CompanionPerceptionSnapshot perception = companion.getPerceptionSnapshot();
        if (perception.nearbyHostileCount() > 0) {
            return Optional.of(this.autoCombatTask.create(currentTick, "nearby_hostile"));
        }
        if (perception.nearbyCropBlocks() > 0 || !companion.getBehaviorSettings().getRequestedFarmingTarget().isBlank()) {
            return Optional.of(this.autoFarmTask.create(currentTick, companion.getBehaviorSettings().getRequestedFarmingTarget()));
        }
        if (perception.nearbyDroppedItemCount() > 0 || !companion.getBehaviorSettings().getRequestedResource().isBlank()) {
            return Optional.of(this.autoGatherTask.create(currentTick, companion.getBehaviorSettings().getRequestedResource()));
        }
        if (!companion.getBehaviorSettings().getRequestedBuild().isBlank()) {
            return Optional.of(this.autoBuildTask.create(currentTick, companion.getBehaviorSettings().getRequestedBuild()));
        }
        return Optional.of(this.autoExploreTask.create(currentTick, companion.getBehaviorSettings().getRequestedExplorationTarget()));
    }

    public String statusCode(CompanionEntity companion, long currentTick) {
        return suggestIdleTask(companion, currentTick)
            .map(task -> "task:suggestion:action=" + task.actionId() + ":goal=" + task.goal())
            .orElse("task:suggestion:none");
    }

    public JsonObject buildSuggestionParams(String reason) {
        JsonObject params = new JsonObject();
        params.addProperty("reason", reason == null ? "idle" : reason);
        return params;
    }
}
