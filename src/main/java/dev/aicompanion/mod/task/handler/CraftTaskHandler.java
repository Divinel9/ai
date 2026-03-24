package dev.aicompanion.mod.task.handler;

import java.util.List;
import java.util.Map;

public final class CraftTaskHandler extends AbstractSimpleTaskHandler {
    public CraftTaskHandler() {
        super("CRAFT", 140.0D, List.of("materials"));
    }

    @Override
    public boolean canHandle(String taskType) {
        return taskType != null && taskType.toLowerCase(java.util.Locale.ROOT).contains("craft");
    }

    @Override
    public String handle(String taskType, Map<String, Object> params) {
        String item = getString(params, "item", "unknown");
        int quantity = Math.max(1, getInt(params, "quantity", 1));
        boolean hasMaterials = getBoolean(params, "materials", true);
        return "task:craft:status=" + (hasMaterials ? "ready" : "missing_materials")
            + ":item=" + item
            + ":quantity=" + quantity;
    }

    public boolean hasMaterials(Map<String, Integer> required, Map<String, Integer> available) {
        if (required == null || required.isEmpty()) {
            return true;
        }
        if (available == null) {
            return false;
        }
        for (Map.Entry<String, Integer> entry : required.entrySet()) {
            if (available.getOrDefault(entry.getKey(), 0) < Math.max(0, entry.getValue())) {
                return false;
            }
        }
        return true;
    }
}
