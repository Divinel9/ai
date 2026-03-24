package dev.aicompanion.mod.task.handler;

import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class TransportTaskHandler extends AbstractSimpleTaskHandler {
    public TransportTaskHandler() {
        super("TRANSPORT", 250.0D, List.of("inventory_space"));
    }

    @Override
    public boolean canHandle(String taskType) {
        return taskType != null && taskType.toLowerCase(Locale.ROOT).contains("transport");
    }

    @Override
    public String handle(String taskType, Map<String, Object> params) {
        String status = requiredParamStatus(params, "from", "to", "item");
        if (!getBoolean(params, "inventory_space", true)) {
            status = "missing_inventory_space";
        }
        return "task:transport:status=" + status
            + ":travel_time=" + estimateTravelTime(getInt(params, "distance", 16), Boolean.TRUE.equals(params == null ? null : params.get("hasHorse")));
    }

    public int estimateTravelTime(int distance, boolean hasHorse) {
        int speed = hasHorse ? 8 : 4;
        return Math.max(1, distance) * speed;
    }
}
