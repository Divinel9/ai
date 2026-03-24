package dev.aicompanion.mod.task.learning;

import java.util.List;
import java.util.Map;

public final class PrerequisiteSkillChecker {
    public static final int PREREQUISITE_MIN_LEVEL = 20;
    private final SkillDependencyGraphBuilder graphBuilder = new SkillDependencyGraphBuilder();

    public List<String> checkPrerequisites(String targetSkill, Map<String, Integer> skillLevels) {
        if (targetSkill == null || targetSkill.isBlank() || skillLevels == null) {
            return List.of();
        }
        Map<String, List<String>> graph = graphBuilder.buildGraph(List.of(targetSkill));
        return graph.getOrDefault(targetSkill.toLowerCase(java.util.Locale.ROOT), List.of()).stream()
            .filter(dependency -> skillLevels.getOrDefault(dependency, 0) < PREREQUISITE_MIN_LEVEL)
            .toList();
    }
}
