package dev.aicompanion.mod.task.handler;

import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class TradeTaskHandler extends AbstractSimpleTaskHandler {
    public TradeTaskHandler() {
        super("TRADE", 90.0D, List.of("emerald"));
    }

    @Override
    public boolean canHandle(String taskType) {
        return taskType != null && taskType.toLowerCase(Locale.ROOT).contains("trade");
    }

    @Override
    public String handle(String taskType, Map<String, Object> params) {
        String item = getString(params, "item", "unknown");
        int price = Math.max(0, getInt(params, "price", 0));
        String status = requiredParamStatus(params, "target");
        if (!getBoolean(params, "emerald", true) && !isProfitable(item, price)) {
            status = "unavailable";
        }
        return "task:trade:status=" + status
            + ":item=" + item
            + ":profitable=" + isProfitable(item, price);
    }

    public boolean isProfitable(String item, int price) {
        String normalized = item == null ? "" : item.toLowerCase(Locale.ROOT);
        if ("emerald".equals(normalized)) {
            return price <= 1;
        }
        if (normalized.contains("diamond")) {
            return price <= 12;
        }
        return price <= 6;
    }
}
