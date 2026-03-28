package dev.aicompanion.mod.gather;

import java.util.List;

final class FarmingToolManager {
    static final int TOOL_DURABILITY_WARNING = 20;
    static final double WOOD_HOE_EFFICIENCY = 0.5D;
    static final double IRON_HOE_EFFICIENCY = 0.8D;
    static final double DIAMOND_HOE_EFFICIENCY = 1.0D;

    String selectBestTool(String taskType, List<String> availableTools) {
        if (availableTools == null || availableTools.isEmpty()) {
            return "hand";
        }
        String normalizedTask = taskType == null ? "" : taskType.toLowerCase(java.util.Locale.ROOT);
        if (normalizedTask.contains("till")) {
            return prefer(availableTools, "hoe");
        }
        if (normalizedTask.contains("harvest")) {
            return prefer(availableTools, "scythe", "hoe", "shears");
        }
        if (normalizedTask.contains("water")) {
            return prefer(availableTools, "bucket");
        }
        return (availableTools == null || availableTools.isEmpty()) ? "hand" : availableTools.get(0).toLowerCase(java.util.Locale.ROOT);
    }

    int checkToolDurability(String toolId) {
        if (toolId == null || toolId.isBlank()) {
            return 0;
        }
        int delimiter = toolId.lastIndexOf('@');
        if (delimiter < 0 || delimiter == toolId.length() - 1) {
            return 100;
        }
        try {
            return Integer.parseInt(toolId.substring(delimiter + 1));
        } catch (NumberFormatException ignored) {
            return 100;
        }
    }

    String emitCode(String toolId, int durability) {
        String normalized = toolId == null || toolId.isBlank() ? "hand" : toolId.toLowerCase(java.util.Locale.ROOT);
        return "farm:tool:selected=" + normalized + ":durability=" + Math.max(0, durability);
    }

    boolean needsReplacement(int durability) {
        return Math.max(0, durability) <= TOOL_DURABILITY_WARNING;
    }

    double efficiency(String toolId) {
        String normalized = toolId == null ? "" : toolId.toLowerCase(java.util.Locale.ROOT);
        if (normalized.contains("diamond")) {
            return DIAMOND_HOE_EFFICIENCY;
        }
        if (normalized.contains("iron")) {
            return IRON_HOE_EFFICIENCY;
        }
        if (normalized.contains("wood")) {
            return WOOD_HOE_EFFICIENCY;
        }
        return 0.3D;
    }

    private String prefer(List<String> tools, String... keywords) {
        for (String keyword : keywords) {
            for (String tool : tools) {
                if (tool != null && tool.toLowerCase(java.util.Locale.ROOT).contains(keyword)) {
                    return tool.toLowerCase(java.util.Locale.ROOT);
                }
            }
        }
        return (tools == null || tools.isEmpty()) ? "hand" : tools.get(0).toLowerCase(java.util.Locale.ROOT);
    }
}
