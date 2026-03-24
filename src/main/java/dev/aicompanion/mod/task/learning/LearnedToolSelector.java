package dev.aicompanion.mod.task.learning;

import java.util.Map;
import java.util.Optional;

public final class LearnedToolSelector {
    private static final Map<String, String> DEFAULT_TOOLS = Map.of(
        "stone", "pickaxe",
        "ore", "pickaxe",
        "wood", "axe",
        "dirt", "shovel"
    );

    public Optional<String> selectTool(String blockType) {
        if (blockType == null || blockType.isBlank()) {
            return Optional.empty();
        }
        return DEFAULT_TOOLS.entrySet().stream()
            .filter(entry -> blockType.contains(entry.getKey()))
            .map(Map.Entry::getValue)
            .findFirst();
    }
}
