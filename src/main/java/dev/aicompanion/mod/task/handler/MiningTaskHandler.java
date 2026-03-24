package dev.aicompanion.mod.task.handler;

import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class MiningTaskHandler extends AbstractSimpleTaskHandler {
    public MiningTaskHandler() {
        super("MINE", 200.0D, List.of("pickaxe"));
    }

    @Override
    public boolean canHandle(String taskType) {
        return taskType != null && taskType.toLowerCase(Locale.ROOT).contains("mine");
    }

    @Override
    public String handle(String taskType, Map<String, Object> params) {
        String ore = getString(params, "ore", "stone");
        String status = requiredParamStatus(params, "depth");
        if (!getBoolean(params, "pickaxe", true)) {
            status = "missing_pickaxe";
        } else if (getBoolean(params, "lava", false)) {
            status = "blocked_lava";
        }
        return "task:mine:status=" + status
            + ":ore=" + ore
            + ":optimal_y=" + getOptimalY(ore);
    }

    public int getOptimalY(String oreType) {
        return switch (oreType == null ? "" : oreType.toLowerCase(Locale.ROOT)) {
            case "diamond" -> -58;
            case "iron" -> 15;
            case "coal" -> 96;
            case "redstone" -> -58;
            default -> 32;
        };
    }
}
