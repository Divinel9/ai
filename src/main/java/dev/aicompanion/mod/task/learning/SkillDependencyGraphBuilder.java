package dev.aicompanion.mod.task.learning;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class SkillDependencyGraphBuilder {
    public static final int MAX_SKILL_DEPENDENCIES = 5;

    public Map<String, List<String>> buildGraph(List<String> allSkills) {
        if (allSkills == null || allSkills.isEmpty()) {
            return Map.of();
        }
        Map<String, List<String>> graph = new LinkedHashMap<>();
        for (String skill : allSkills) {
            String normalized = normalize(skill);
            if (normalized.isBlank()) {
                continue;
            }
            graph.put(normalized, List.copyOf(dependenciesFor(normalized)));
        }
        return Map.copyOf(graph);
    }

    private static List<String> dependenciesFor(String skill) {
        List<String> dependencies = new ArrayList<>();
        if (skill.contains("mining")) {
            dependencies.add("tool_use");
        }
        if (skill.contains("building")) {
            dependencies.add("material_management");
        }
        if (skill.contains("combat")) {
            dependencies.add("movement");
        }
        if (skill.contains("enchant")) {
            dependencies.add("xp_management");
            dependencies.add("tool_use");
        }
        while (dependencies.size() > MAX_SKILL_DEPENDENCIES) {
            dependencies.removeLast();
        }
        return dependencies;
    }

    private static String normalize(String skill) {
        return skill == null ? "" : skill.trim().toLowerCase(Locale.ROOT);
    }
}
