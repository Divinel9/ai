package dev.aicompanion.mod.task;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class TaskDecomposer {
    private final Map<String, List<String>> decompositionRules = new HashMap<>();

    public TaskDecomposer() {
        registerRule("build_house", List.of("gather_wood", "craft_planks", "place_walls", "place_roof", "place_door"));
    }

    public List<String> decompose(String goalType) {
        if (goalType == null || goalType.isBlank()) {
            return List.of();
        }
        return List.copyOf(this.decompositionRules.getOrDefault(goalType, List.of(goalType)));
    }

    public void registerRule(String goalType, List<String> subtasks) {
        if (goalType != null && !goalType.isBlank() && subtasks != null && !subtasks.isEmpty()) {
            this.decompositionRules.put(goalType, List.copyOf(subtasks));
        }
    }
}
