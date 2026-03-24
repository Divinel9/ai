package dev.aicompanion.mod.task.handler;

import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class DefendTaskHandler extends AbstractSimpleTaskHandler {
    public DefendTaskHandler() {
        super("DEFEND", 160.0D, List.of("weapon", "shield"));
    }

    @Override
    public boolean canHandle(String taskType) {
        return taskType != null && taskType.toLowerCase(Locale.ROOT).contains("defend");
    }

    @Override
    public String handle(String taskType, Map<String, Object> params) {
        int radius = getDefenseRadius(params);
        String status = requiredParamStatus(params, "location");
        if (getInt(params, "hostiles", 0) >= 3) {
            status = "engage";
        }
        return "task:defend:status=" + status + ":radius=" + radius;
    }

    public int getDefenseRadius(Map<String, Object> params) {
        return Math.max(4, getInt(params, "radius", 8));
    }
}
