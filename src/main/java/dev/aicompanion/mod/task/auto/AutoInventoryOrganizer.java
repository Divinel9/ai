package dev.aicompanion.mod.task.auto;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class AutoInventoryOrganizer {
    public static final int ORGANIZE_COOLDOWN_TICKS = 1200;
    private static final Map<String, List<String>> CATEGORY_TARGETS = Map.of(
        "tools", List.of("pickaxe", "axe", "shovel", "sword"),
        "resources", List.of("ore", "ingot", "cobblestone", "wood"),
        "food", List.of("bread", "food"),
        "utility", List.of("torch", "bucket", "map")
    );

    public OrganizationResult organize(CompanionEntity companion) {
        if (companion == null || companion.getInventoryController() == null) {
            return new OrganizationResult(Map.of(), 0);
        }
        Map<String, Integer> categoryTotals = new LinkedHashMap<>();
        for (Map.Entry<String, List<String>> entry : CATEGORY_TARGETS.entrySet()) {
            int total = entry.getValue().stream()
                .mapToInt(target -> companion.getInventoryController().countMatchingTarget(target))
                .sum();
            if (total > 0) {
                categoryTotals.put(entry.getKey(), total);
            }
        }
        return new OrganizationResult(Map.copyOf(categoryTotals), categoryTotals.size());
    }

    public record OrganizationResult(Map<String, Integer> categoryTotals, int categoryCount) {
        public OrganizationResult {
            categoryTotals = categoryTotals == null ? Map.of() : Map.copyOf(categoryTotals);
            categoryCount = Math.max(0, categoryCount);
        }
    }
}
