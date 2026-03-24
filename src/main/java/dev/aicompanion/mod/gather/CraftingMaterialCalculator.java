package dev.aicompanion.mod.gather;

import java.util.Map;

final class CraftingMaterialCalculator {
    static final int MAX_RECIPE_LOOKUP_DEPTH = 5;

    private final CraftingDependencyResolver dependencyResolver = new CraftingDependencyResolver();

    Map<String, Integer> calculateRequired(String targetItem, int quantity) {
        return this.dependencyResolver.resolveDependencyChain(targetItem, quantity);
    }
}
