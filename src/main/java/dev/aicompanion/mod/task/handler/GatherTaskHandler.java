package dev.aicompanion.mod.task.handler;

import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class GatherTaskHandler extends AbstractSimpleTaskHandler {
    public GatherTaskHandler() {
        super("GATHER", 180.0D, List.of("inventory_space"));
    }

    @Override
    public boolean canHandle(String taskType) {
        return taskType != null && taskType.toLowerCase(Locale.ROOT).contains("gather");
    }

    @Override
    public String handle(String taskType, Map<String, Object> params) {
        String resource = getString(params, "resource", "unknown");
        int amount = Math.max(1, getInt(params, "amount", 1));
        String status = getBoolean(params, "inventory_space", true) ? "accepted" : "deposit_required";
        return "task:gather:status=" + status + ":resource=" + resource + ":time=" + estimateGatherTime(resource, amount);
    }

    public int estimateGatherTime(String resource, int amount) {
        int rate = switch (resource == null ? "" : resource.toLowerCase(Locale.ROOT)) {
            case "wood", "log" -> 12;
            case "flower", "seed" -> 6;
            default -> 10;
        };
        return Math.max(1, amount) * rate;
    }
}
