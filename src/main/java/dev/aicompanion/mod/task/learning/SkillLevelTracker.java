package dev.aicompanion.mod.task.learning;

import java.util.HashMap;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class SkillLevelTracker {
    public static final double XP_PER_SUCCESS = 10.0D;
    public static final double LEVEL_UP_MULTIPLIER = 1.5D;
    public static final int MAX_SKILL_LEVEL = 100;
    public static final double BASE_XP_FOR_LEVEL = 100.0D;
    private static final double FAILURE_XP_PENALTY = 2.5D;
    private static final int HISTORY_LIMIT = 20;
    private final Map<String, Integer> levels = new HashMap<>();
    private final Map<String, Double> experience = new HashMap<>();
    private final Map<String, List<Integer>> levelHistory = new HashMap<>();

    public int getSkillLevel(String skillName) {
        return levels.getOrDefault(normalize(skillName), 0);
    }

    public void recordOutcome(String skillName, boolean success) {
        String normalized = normalize(skillName);
        if (normalized.isBlank()) {
            return;
        }
        double currentXp = this.experience.getOrDefault(normalized, 0.0D);
        double updatedXp = success
            ? currentXp + XP_PER_SUCCESS
            : Math.max(0.0D, currentXp - FAILURE_XP_PENALTY);
        applyExperience(normalized, updatedXp);
    }

    public double experience(String skillName) {
        return this.experience.getOrDefault(normalize(skillName), 0.0D);
    }

    public double xpToNextLevel(String skillName) {
        String normalized = normalize(skillName);
        int currentLevel = getSkillLevel(normalized);
        if (currentLevel >= MAX_SKILL_LEVEL) {
            return 0.0D;
        }
        double currentXp = this.experience.getOrDefault(normalized, 0.0D);
        return Math.max(0.0D, requiredExperienceForLevel(currentLevel + 1) - currentXp);
    }

    public void applyDecay(String skillName, int decayedLevel) {
        String normalized = normalize(skillName);
        if (normalized.isBlank()) {
            return;
        }
        int safeLevel = Math.max(0, Math.min(MAX_SKILL_LEVEL, decayedLevel));
        this.levels.put(normalized, safeLevel);
        rememberLevel(normalized, safeLevel);
    }

    public List<Integer> levelHistory(String skillName) {
        String normalized = normalize(skillName);
        return List.copyOf(this.levelHistory.getOrDefault(normalized, List.of()));
    }

    public Set<String> skillNames() {
        return Set.copyOf(this.levels.keySet());
    }

    Map<String, Integer> snapshotLevels() {
        return Map.copyOf(new LinkedHashMap<>(this.levels));
    }

    Map<String, Double> snapshotExperience() {
        return Map.copyOf(new LinkedHashMap<>(this.experience));
    }

    void restoreState(String skillName, double xp, List<Integer> history) {
        String normalized = normalize(skillName);
        if (normalized.isBlank()) {
            return;
        }
        applyExperience(normalized, xp);
        if (history != null && !history.isEmpty()) {
            this.levelHistory.put(normalized, new ArrayList<>(history));
            this.levels.put(normalized, Math.max(0, history.get(history.size() - 1)));
        }
    }

    void resetSkill(String skillName) {
        String normalized = normalize(skillName);
        if (normalized.isBlank()) {
            return;
        }
        this.levels.remove(normalized);
        this.experience.remove(normalized);
        this.levelHistory.remove(normalized);
    }

    void resetAll() {
        this.levels.clear();
        this.experience.clear();
        this.levelHistory.clear();
    }

    private void applyExperience(String skillName, double xp) {
        String normalized = normalize(skillName);
        double safeXp = Math.max(0.0D, xp);
        this.experience.put(normalized, safeXp);
        int previousLevel = this.levels.getOrDefault(normalized, 0);
        int updatedLevel = levelForExperience(safeXp);
        this.levels.put(normalized, updatedLevel);
        if (updatedLevel != previousLevel || this.levelHistory.get(normalized) == null) {
            rememberLevel(normalized, updatedLevel);
        }
    }

    private int levelForExperience(double xp) {
        if (xp <= 0.0D) {
            return 0;
        }
        int level = 1;
        while (level < MAX_SKILL_LEVEL && xp >= requiredExperienceForLevel(level + 1)) {
            level++;
        }
        return Math.max(0, Math.min(MAX_SKILL_LEVEL, level));
    }

    private double requiredExperienceForLevel(int level) {
        if (level <= 1) {
            return 0.0D;
        }
        double total = 0.0D;
        double requirement = BASE_XP_FOR_LEVEL;
        for (int currentLevel = 2; currentLevel <= level; currentLevel++) {
            total += requirement;
            requirement *= LEVEL_UP_MULTIPLIER;
        }
        return total;
    }

    private void rememberLevel(String skillName, int level) {
        List<Integer> history = this.levelHistory.computeIfAbsent(skillName, ignored -> new ArrayList<>());
        history.add(level);
        while (history.size() > HISTORY_LIMIT) {
            history.remove(0);
        }
    }

    private static String normalize(String skillName) {
        return skillName == null ? "" : skillName.trim().toLowerCase(Locale.ROOT);
    }
}
