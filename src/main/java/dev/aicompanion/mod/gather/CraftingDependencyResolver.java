package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.gather.crafting.RecipeMaterialCalculator;
import java.util.LinkedHashMap;
import java.util.Map;

final class CraftingDependencyResolver {
    static final int MAX_DEPENDENCY_DEPTH = 5;

    Map<String, Integer> resolveDependencyChain(String targetItem, int quantity) {
        Map<String, Integer> resolved = new LinkedHashMap<>();
        resolveInto(targetItem, quantity, 0, resolved);
        return Map.copyOf(resolved);
    }

    Map<String, Integer> getMissingResources(String targetItem, int quantity, Map<String, Integer> inventory) {
        Map<String, Integer> required = resolveDependencyChain(targetItem, quantity);
        Map<String, Integer> missing = new LinkedHashMap<>();
        required.forEach((itemId, count) -> {
            int available = inventory == null ? 0 : inventory.getOrDefault(itemId, 0);
            if (available < count) {
                missing.put(itemId, count - available);
            }
        });
        return Map.copyOf(missing);
    }

    private void resolveInto(String targetItem, int quantity, int depth, Map<String, Integer> resolved) {
        if (targetItem == null || targetItem.isBlank() || quantity <= 0) {
            return;
        }
        if (depth >= MAX_DEPENDENCY_DEPTH || !RecipeMaterialCalculator.supportsRecipe(targetItem)) {
            resolved.merge(normalize(targetItem), quantity, Integer::sum);
            return;
        }
        Map<String, Integer> recipe = RecipeMaterialCalculator.calculateMaterials(targetItem, quantity);
        if (recipe.isEmpty()) {
            resolved.merge(normalize(targetItem), quantity, Integer::sum);
            return;
        }
        recipe.forEach((itemId, count) -> resolveInto(itemId, count, depth + 1, resolved));
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(java.util.Locale.ROOT);
    }
}
