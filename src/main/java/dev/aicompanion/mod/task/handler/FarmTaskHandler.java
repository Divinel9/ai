package dev.aicompanion.mod.task.handler;

import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class FarmTaskHandler extends AbstractSimpleTaskHandler {
    public FarmTaskHandler() {
        super("FARM", 220.0D, List.of("hoe", "seeds"));
    }

    @Override
    public boolean canHandle(String taskType) {
        return taskType != null && taskType.toLowerCase(Locale.ROOT).contains("farm");
    }

    @Override
    public String handle(String taskType, Map<String, Object> params) {
        String crop = getString(params, "crop", "wheat");
        int area = Math.max(1, getInt(params, "area", 1));
        String status = requiredParamStatus(params, "location");
        if (!getBoolean(params, "hoe", true)) {
            status = "missing_hoe";
        } else if (!getBoolean(params, "seeds", true)) {
            status = "missing_seeds";
        }
        return "task:farm:status=" + status
            + ":crop=" + crop
            + ":yield=" + getExpectedYield(crop, area);
    }

    public int getExpectedYield(String crop, int area) {
        int multiplier = switch (crop == null ? "" : crop.toLowerCase(Locale.ROOT)) {
            case "carrot", "potato" -> 3;
            case "beetroot" -> 2;
            default -> 2;
        };
        return Math.max(1, area) * multiplier;
    }
}
