package dev.aicompanion.mod.task.learning;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class SkillCategoryGrouper {
    public static final int CATEGORY_COUNT = 8;
    private static final Map<String, String> CATEGORY_BY_SKILL = Map.ofEntries(
        Map.entry("combat", "combat"),
        Map.entry("defense", "combat"),
        Map.entry("mining", "mining"),
        Map.entry("digging", "mining"),
        Map.entry("building", "building"),
        Map.entry("repair", "building"),
        Map.entry("farming", "farming"),
        Map.entry("breeding", "farming"),
        Map.entry("trading", "trading"),
        Map.entry("crafting", "utility"),
        Map.entry("smelting", "utility"),
        Map.entry("navigation", "navigation"),
        Map.entry("exploration", "navigation"),
        Map.entry("memory", "memory"),
        Map.entry("observation", "observation")
    );

    public Map<String, List<String>> groupByCategory(List<String> allSkills) {
        Map<String, List<String>> grouped = new LinkedHashMap<>();
        if (allSkills == null || allSkills.isEmpty()) {
            return grouped;
        }
        for (String skill : allSkills) {
            String normalizedSkill = normalize(skill);
            if (normalizedSkill.isBlank()) {
                continue;
            }
            String category = CATEGORY_BY_SKILL.getOrDefault(normalizedSkill, "misc");
            grouped.computeIfAbsent(category, ignored -> new ArrayList<>()).add(normalizedSkill);
        }
        grouped.replaceAll((ignored, skills) -> List.copyOf(skills));
        return Map.copyOf(grouped);
    }

    private static String normalize(String skillName) {
        return skillName == null ? "" : skillName.trim().toLowerCase(Locale.ROOT);
    }
}
