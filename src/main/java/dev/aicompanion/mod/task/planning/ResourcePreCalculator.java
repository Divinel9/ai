package dev.aicompanion.mod.task.planning;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class ResourcePreCalculator {
    public static final int RESOURCE_BUFFER_PERCENT = 10;
    private static final int MAX_RECIPE_DEPTH = 5;

    public ResourceRequirement calculateRequired(PlanDag dag) {
        Map<String, Integer> requirements = new LinkedHashMap<>();
        if (dag == null) {
            return new ResourceRequirement(Map.of());
        }
        for (PlanDag.PlanNode node : dag.nodes()) {
            accumulate(requirements, node.actionId(), 1, 0);
        }
        return new ResourceRequirement(requirements);
    }

    static int buffered(int baseAmount) {
        return Math.max(1, baseAmount + (int) Math.round(baseAmount * (RESOURCE_BUFFER_PERCENT / 100.0D)));
    }

    private static void accumulate(Map<String, Integer> requirements, String actionId, int amount, int depth) {
        if (requirements == null || depth >= MAX_RECIPE_DEPTH) {
            return;
        }
        String normalized = actionId == null ? "" : actionId.toLowerCase(Locale.ROOT);
        if (normalized.isBlank()) {
            return;
        }
        if (normalized.contains("diamond_sword")) {
            requirements.merge("diamond", buffered(amount * 2), Integer::sum);
            requirements.merge("stick", buffered(amount), Integer::sum);
            requirements.merge("plank", buffered(amount * 2), Integer::sum);
            return;
        }
        if (normalized.contains("craft")) {
            requirements.merge("inventory_space", buffered(amount), Integer::sum);
        }
        if (normalized.contains("build")) {
            requirements.merge("building_material", buffered(amount * 8), Integer::sum);
            requirements.merge("tool_durability", buffered(amount), Integer::sum);
            return;
        }
        if (normalized.contains("dig") || normalized.contains("mine")) {
            requirements.merge("pickaxe_durability", buffered(amount), Integer::sum);
            requirements.merge("torch", buffered(Math.max(1, amount / 2)), Integer::sum);
            return;
        }
        if (normalized.contains("gather")) {
            requirements.merge("inventory_space", buffered(amount), Integer::sum);
            return;
        }
        if (normalized.contains("trade")) {
            requirements.merge("emerald", buffered(Math.max(1, amount)), Integer::sum);
            return;
        }
        requirements.merge(normalized.replace(':', '_'), buffered(amount), Integer::sum);
    }

    public record ResourceRequirement(Map<String, Integer> totals) {
        public ResourceRequirement {
            totals = totals == null ? Map.of() : Map.copyOf(totals);
        }
    }
}
