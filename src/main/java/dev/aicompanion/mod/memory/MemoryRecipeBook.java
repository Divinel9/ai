package dev.aicompanion.mod.memory;

import java.util.Set;

public final class MemoryRecipeBook {
    private static final Set<String> RECIPES = Set.of("pickaxe", "axe", "sword", "bread", "torch", "chest", "furnace", "planks", "stairs", "boat");

    public String build(MemorySystem memorySystem) {
        int crafts = MemoryAdvancedReportSupport.countByTokens(memorySystem, "craft", "recipe");
        String top = MemoryAdvancedReportSupport.topToken(memorySystem, RECIPES);
        return "memory:recipe_book:crafts=" + crafts + ":top=" + top + ":latest=" + MemoryAdvancedReportSupport.latestSummary(memorySystem, "craft", "recipe");
    }
}
