package dev.aicompanion.mod.gather;

import java.util.LinkedHashMap;
import java.util.Map;

final class ResourceBudgetPlanner {
    static final float BUDGET_BUILD_RESERVE_PCT = 0.3F;
    static final float BUDGET_COMBAT_RESERVE_PCT = 0.2F;
    static final float BUDGET_DEFAULT_RESERVE_PCT = 0.1F;

    Map<String, Integer> planBudget(String taskType, Map<String, Integer> available) {
        Map<String, Integer> budget = new LinkedHashMap<>();
        Map<String, Integer> safeAvailable = available == null ? Map.of() : available;
        float reserve = "build".equals(taskType) ? BUDGET_BUILD_RESERVE_PCT : ("combat".equals(taskType) ? BUDGET_COMBAT_RESERVE_PCT : BUDGET_DEFAULT_RESERVE_PCT);
        safeAvailable.forEach((itemId, count) -> budget.put(itemId, Math.max(0, count - Math.round(count * reserve))));
        return Map.copyOf(budget);
    }
}
