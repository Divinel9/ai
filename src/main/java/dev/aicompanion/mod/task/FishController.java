package dev.aicompanion.mod.task;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.UtilityTaskController;

public final class FishController {
    public boolean startFish(CompanionEntity companion, String targetHint) {
        UtilityTaskController controller = utilityController(companion);
        return controller != null && controller.startFishing(companion, targetHint);
    }

    public void stop(CompanionEntity companion, String reason) {
        UtilityTaskController controller = utilityController(companion);
        if (controller != null) {
            controller.stopFishing(companion, reason);
        }
    }

    public String progress(CompanionEntity companion) {
        UtilityTaskController controller = utilityController(companion);
        return controller == null ? "utility:fishing:idle" : controller.fishingProgressStatus();
    }

    private UtilityTaskController utilityController(CompanionEntity companion) {
        if (companion == null || companion.getCompanionBrain() == null) {
            return null;
        }
        return companion.getCompanionBrain().getUtilityTaskController();
    }
}
