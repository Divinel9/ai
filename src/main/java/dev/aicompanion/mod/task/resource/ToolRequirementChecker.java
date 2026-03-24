package dev.aicompanion.mod.task.resource;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Locale;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;

public final class ToolRequirementChecker {
    public static final int TOOL_DURABILITY_MIN_PERCENT = 10;

    public ToolCheckResult checkTools(dev.aicompanion.mod.task.CompanionTask task, CompanionEntity companion) {
        if (task == null || companion == null) {
            return new ToolCheckResult(false, "missing_context");
        }
        String requiredTool = readRequiredTool(task.params());
        if (requiredTool.isBlank()) {
            return new ToolCheckResult(true, "none");
        }
        if (isSuitable(companion.getMainHandStack(), requiredTool) || isSuitable(companion.getOffHandStack(), requiredTool)) {
            return new ToolCheckResult(true, requiredTool);
        }
        if (companion.getInventoryController() != null && companion.getInventoryController().countMatchingTarget(requiredTool) > 0) {
            return new ToolCheckResult(true, requiredTool);
        }
        return new ToolCheckResult(false, requiredTool);
    }

    private static String readRequiredTool(JsonObject params) {
        if (params == null || !params.has("required_tool")) {
            return "";
        }
        return params.get("required_tool").getAsString().toLowerCase(Locale.ROOT);
    }

    private static boolean isSuitable(ItemStack stack, String requiredTool) {
        if (stack == null || stack.isEmpty() || requiredTool == null || requiredTool.isBlank()) {
            return false;
        }
        if (stack.isDamageable() && stack.getMaxDamage() > 0) {
            int remainingPercent = ((stack.getMaxDamage() - stack.getDamage()) * 100) / stack.getMaxDamage();
            if (remainingPercent < TOOL_DURABILITY_MIN_PERCENT) {
                return false;
            }
        }
        String itemId = Registries.ITEM.getId(stack.getItem()).getPath();
        return itemId.contains(requiredTool);
    }

    public record ToolCheckResult(boolean available, String requiredTool) {
        public ToolCheckResult {
            requiredTool = requiredTool == null || requiredTool.isBlank() ? "none" : requiredTool;
        }
    }
}
