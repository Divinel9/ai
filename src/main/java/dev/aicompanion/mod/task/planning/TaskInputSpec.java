package dev.aicompanion.mod.task.planning;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.resource.ToolRequirementChecker;
import java.util.Locale;

public final class TaskInputSpec {
    public static final boolean INPUT_CHECK_STRICT = true;
    private static final String INPUT_ITEM_KEY = "input_item";
    private static final String INPUT_COUNT_KEY = "input_count";
    private static final String MIN_FREE_SLOTS_KEY = "min_free_slots";

    public boolean validateInput(CompanionTask task, CompanionEntity companion) {
        if (task == null || companion == null) {
            return !INPUT_CHECK_STRICT;
        }
        ToolRequirementChecker.ToolCheckResult toolCheck = new ToolRequirementChecker().checkTools(task, companion);
        if (!toolCheck.available() && !"none".equals(toolCheck.requiredTool())) {
            return false;
        }
        String inputItem = readInputItem(task.params());
        int inputCount = readInputCount(task.params());
        if (!inputItem.isBlank()) {
            if (companion.getInventoryController() == null) {
                return false;
            }
            if (companion.getInventoryController().countMatchingTarget(inputItem) < inputCount) {
                return false;
            }
        }
        int minFreeSlots = readMinFreeSlots(task.params());
        return companion.getInventoryController() == null || companion.getInventoryController().estimatedFreeCapacity() >= minFreeSlots;
    }

    private static String readInputItem(JsonObject params) {
        if (params == null || !params.has(INPUT_ITEM_KEY)) {
            return "";
        }
        return params.get(INPUT_ITEM_KEY).getAsString().trim().toLowerCase(Locale.ROOT);
    }

    private static int readInputCount(JsonObject params) {
        if (params == null || !params.has(INPUT_COUNT_KEY)) {
            return 1;
        }
        return Math.max(1, params.get(INPUT_COUNT_KEY).getAsInt());
    }

    private static int readMinFreeSlots(JsonObject params) {
        if (params == null || !params.has(MIN_FREE_SLOTS_KEY)) {
            return 0;
        }
        return Math.max(0, params.get(MIN_FREE_SLOTS_KEY).getAsInt());
    }
}
