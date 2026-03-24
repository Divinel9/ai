package dev.aicompanion.mod.gather;

import java.util.List;

final class FarmingToolSelector {
    record ToolPlan(String toolId, int durability, double efficiency, boolean replaceSoon) {}

    private final FarmingToolManager farmingToolManager = new FarmingToolManager();

    ToolPlan select(String taskType, List<String> availableTools) {
        String toolId = this.farmingToolManager.selectBestTool(taskType, availableTools == null ? List.of() : availableTools);
        int durability = this.farmingToolManager.checkToolDurability(toolId);
        double efficiency = this.farmingToolManager.efficiency(toolId);
        return new ToolPlan(toolId, durability, efficiency, this.farmingToolManager.needsReplacement(durability));
    }

    String emitCode(ToolPlan plan) {
        ToolPlan resolved = plan == null ? new ToolPlan("hand", 100, 0.3D, false) : plan;
        return "farm:tool_select:item=" + resolved.toolId()
            + ":durability=" + resolved.durability()
            + ":efficiency=" + String.format(java.util.Locale.ROOT, "%.2f", resolved.efficiency())
            + ":replace=" + resolved.replaceSoon();
    }
}
