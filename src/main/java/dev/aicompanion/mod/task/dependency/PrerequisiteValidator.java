package dev.aicompanion.mod.task.dependency;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.resource.ToolRequirementChecker;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class PrerequisiteValidator {
    public static final int MAX_PREREQUISITES = 10;
    private static final String REQUIRED_ITEM_KEY = "required_item";
    private static final String REQUIRED_COUNT_KEY = "required_count";
    private static final String MIN_HEALTH_PERCENT_KEY = "min_health_percent";

    public List<String> validatePrerequisites(CompanionTask task, CompanionEntity companion) {
        List<String> missing = new ArrayList<>();
        if (task == null || companion == null) {
            missing.add("missing_context");
            return List.copyOf(missing);
        }

        ToolRequirementChecker.ToolCheckResult toolCheck = new ToolRequirementChecker().checkTools(task, companion);
        if (!toolCheck.available()) {
            missing.add("tool:" + toolCheck.requiredTool());
        }

        String requiredItem = readRequiredItem(task.params());
        int requiredCount = readRequiredCount(task.params());
        if (!requiredItem.isBlank()) {
            int actualCount = companion.getInventoryController() == null ? 0 : companion.getInventoryController().countMatchingTarget(requiredItem);
            if (actualCount < requiredCount) {
                missing.add("item:" + requiredItem + ":" + requiredCount);
            }
        }

        float minHealthPercent = readMinHealthPercent(task.params());
        if (minHealthPercent > 0.0F && companion.getMaxHealth() > 0.0F) {
            float currentPercent = companion.getHealth() / companion.getMaxHealth();
            if (currentPercent < minHealthPercent) {
                missing.add("health:min:" + Math.round(minHealthPercent * 100.0F));
            }
        }

        return List.copyOf(missing.subList(0, Math.min(MAX_PREREQUISITES, missing.size())));
    }

    private static String readRequiredItem(JsonObject params) {
        if (params == null || !params.has(REQUIRED_ITEM_KEY)) {
            return "";
        }
        return params.get(REQUIRED_ITEM_KEY).getAsString().trim().toLowerCase(Locale.ROOT);
    }

    private static int readRequiredCount(JsonObject params) {
        if (params == null || !params.has(REQUIRED_COUNT_KEY)) {
            return 1;
        }
        return Math.max(1, params.get(REQUIRED_COUNT_KEY).getAsInt());
    }

    private static float readMinHealthPercent(JsonObject params) {
        if (params == null || !params.has(MIN_HEALTH_PERCENT_KEY)) {
            return 0.0F;
        }
        return Math.max(0.0F, Math.min(1.0F, params.get(MIN_HEALTH_PERCENT_KEY).getAsFloat()));
    }
}
