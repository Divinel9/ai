package dev.aicompanion.mod.task.auto;

import dev.aicompanion.mod.entity.CompanionEntity;

public final class AutoArrowCrafter {
    public static final int ARROW_LOW_THRESHOLD = 16;
    private static final int ARROWS_PER_BATCH = 4;

    public boolean shouldCraftArrows(CompanionEntity companion) {
        if (companion == null || companion.getInventoryController() == null) {
            return false;
        }
        return companion.getInventoryController().countMatchingTarget("arrow") < ARROW_LOW_THRESHOLD
            && calculateCraftableArrows(companion) > 0;
    }

    public int calculateCraftableArrows(CompanionEntity companion) {
        if (companion == null || companion.getInventoryController() == null) {
            return 0;
        }
        int flint = companion.getInventoryController().countMatchingTarget("flint");
        int stick = companion.getInventoryController().countMatchingTarget("stick");
        int feather = companion.getInventoryController().countMatchingTarget("feather");
        int batches = Math.min(flint, Math.min(stick, feather));
        return Math.max(0, batches * ARROWS_PER_BATCH);
    }
}
