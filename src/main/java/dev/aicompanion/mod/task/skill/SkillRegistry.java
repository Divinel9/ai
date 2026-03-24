package dev.aicompanion.mod.task.skill;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public final class SkillRegistry {
    public static final int MAX_SKILLS = 500;
    public static final double DUPLICATE_THRESHOLD = 0.9D;

    public enum SkillCategory {
        MINING,
        FARMING,
        COMBAT,
        BUILDING,
        CRAFTING,
        TRADING,
        MOVEMENT,
        UTILITY
    }

    public record DuplicateSkillPair(SkillRecord left, SkillRecord right, double similarity) {}

    private final Map<String, SkillRecord> skills = new LinkedHashMap<>();
    private final Map<String, List<SkillRecord>> versionHistory = new LinkedHashMap<>();

    public boolean register(SkillRecord skill) {
        if (skill == null || skill.name().isBlank()) {
            return false;
        }
        if (createsCircularDependency(skill)) {
            throw new IllegalArgumentException("skill.circular_dependency:name=" + skill.name());
        }
        if (this.skills.size() >= MAX_SKILLS && !this.skills.containsKey(skill.name())) {
            evictLowestValueSkill();
        }
        this.skills.put(skill.name(), skill);
        return true;
    }

    public SkillRecord get(String name) {
        return name == null ? null : this.skills.get(name.trim());
    }

    public SkillRecord remove(String name) {
        return name == null ? null : this.skills.remove(name.trim());
    }

    public boolean contains(String name) {
        return name != null && this.skills.containsKey(name.trim());
    }

    public List<SkillRecord> getByCategory(SkillCategory category) {
        SkillCategory safeCategory = category == null ? SkillCategory.UTILITY : category;
        return this.skills.values().stream()
            .filter(skill -> skill.category() == safeCategory)
            .sorted(Comparator.comparing(SkillRecord::name))
            .toList();
    }

    public List<SkillRecord> findByNamePattern(String pattern) {
        String normalizedPattern = normalize(pattern);
        if (normalizedPattern.isBlank()) {
            return allSkills();
        }
        return this.skills.values().stream()
            .filter(skill -> normalize(skill.name()).contains(normalizedPattern))
            .sorted(Comparator.comparing(SkillRecord::name))
            .toList();
    }

    public List<SkillRecord> getTopSkills(int count) {
        return sortedBySuccess(true, count);
    }

    public List<SkillRecord> getBottomSkills(int count) {
        return sortedBySuccess(false, count);
    }

    public List<SkillRecord> getRecentlyUsed(int count) {
        int safeCount = Math.max(0, count);
        return this.skills.values().stream()
            .sorted(Comparator.comparingLong(SkillRecord::lastUsedAt).reversed().thenComparing(SkillRecord::name))
            .limit(safeCount)
            .toList();
    }

    public List<SkillRecord> getUnusedSince(long timestamp) {
        long safeTimestamp = Math.max(0L, timestamp);
        return this.skills.values().stream()
            .filter(skill -> skill.lastUsedAt() < safeTimestamp)
            .sorted(Comparator.comparingLong(SkillRecord::lastUsedAt).thenComparing(SkillRecord::name))
            .toList();
    }

    public int size() {
        return this.skills.size();
    }

    public boolean isFull() {
        return size() >= MAX_SKILLS;
    }

    public List<SkillRecord> findByTag(String tag) {
        String normalizedTag = normalize(tag);
        if (normalizedTag.isBlank()) {
            return List.of();
        }
        return this.skills.values().stream()
            .filter(skill -> skill.tags().stream().map(SkillRegistry::normalize).anyMatch(normalizedTag::equals))
            .sorted(Comparator.comparing(SkillRecord::name))
            .toList();
    }

    public boolean addTag(String name, String tag) {
        SkillRecord existing = get(name);
        if (existing == null) {
            return false;
        }
        LinkedHashSet<String> updated = new LinkedHashSet<>(existing.tags());
        String normalizedTag = normalize(tag);
        if (normalizedTag.isBlank()) {
            return false;
        }
        updated.add(normalizedTag);
        this.skills.put(existing.name(), existing.withTags(updated));
        return true;
    }

    public boolean removeTag(String name, String tag) {
        SkillRecord existing = get(name);
        if (existing == null) {
            return false;
        }
        String normalizedTag = normalize(tag);
        LinkedHashSet<String> updated = new LinkedHashSet<>(existing.tags());
        boolean removed = updated.removeIf(entry -> normalize(entry).equals(normalizedTag));
        if (removed) {
            this.skills.put(existing.name(), existing.withTags(updated));
        }
        return removed;
    }

    public boolean dependenciesSatisfied(SkillRecord skill) {
        if (skill == null) {
            return false;
        }
        for (String dependency : skill.dependencies()) {
            if (!contains(dependency)) {
                return false;
            }
        }
        return true;
    }

    public List<String> missingDependencies(SkillRecord skill) {
        if (skill == null) {
            return List.of();
        }
        return skill.dependencies().stream()
            .filter(dependency -> !contains(dependency))
            .toList();
    }

    public List<List<String>> findCircularDependencies() {
        List<List<String>> cycles = new ArrayList<>();
        Set<String> visited = new LinkedHashSet<>();
        Deque<String> stack = new ArrayDeque<>();
        for (String name : this.skills.keySet()) {
            detectCycles(name, visited, stack, cycles, new LinkedHashSet<>());
        }
        return cycles;
    }

    public List<DuplicateSkillPair> findDuplicates() {
        List<SkillRecord> skillList = allSkills();
        List<DuplicateSkillPair> duplicates = new ArrayList<>();
        for (int leftIndex = 0; leftIndex < skillList.size(); leftIndex++) {
            SkillRecord left = skillList.get(leftIndex);
            for (int rightIndex = leftIndex + 1; rightIndex < skillList.size(); rightIndex++) {
                SkillRecord right = skillList.get(rightIndex);
                double similarity = codeSimilarity(left.code(), right.code());
                if (Objects.equals(normalizeCode(left.code()), normalizeCode(right.code())) || similarity >= DUPLICATE_THRESHOLD) {
                    duplicates.add(new DuplicateSkillPair(left, right, similarity));
                }
            }
        }
        return duplicates;
    }

    public List<SkillRecord> allSkills() {
        return this.skills.values().stream()
            .sorted(Comparator.comparing(SkillRecord::name))
            .toList();
    }

    public Map<String, SkillRecord> snapshot() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(this.skills));
    }

    public List<SkillRecord> history(String name) {
        if (name == null) {
            return List.of();
        }
        return this.versionHistory.getOrDefault(name.trim(), List.of());
    }

    public Map<String, List<SkillRecord>> versionHistorySnapshot() {
        LinkedHashMap<String, List<SkillRecord>> snapshot = new LinkedHashMap<>();
        this.versionHistory.forEach((key, value) -> snapshot.put(key, List.copyOf(value)));
        return Collections.unmodifiableMap(snapshot);
    }

    public void replaceHistory(String name, List<SkillRecord> history) {
        if (name == null || name.isBlank()) {
            return;
        }
        if (history == null || history.isEmpty()) {
            this.versionHistory.remove(name.trim());
            return;
        }
        this.versionHistory.put(name.trim(), List.copyOf(history));
    }

    public void replaceRegistry(Map<String, SkillRecord> replacement) {
        this.skills.clear();
        if (replacement != null) {
            replacement.values().forEach(this::register);
        }
    }

    private List<SkillRecord> sortedBySuccess(boolean descending, int count) {
        int safeCount = Math.max(0, count);
        Comparator<SkillRecord> comparator = Comparator.comparingDouble(SkillRecord::successRate)
            .thenComparingInt(SkillRecord::version)
            .thenComparing(SkillRecord::name);
        if (descending) {
            comparator = comparator.reversed().thenComparing(SkillRecord::name);
        }
        return this.skills.values().stream()
            .sorted(comparator)
            .limit(safeCount)
            .toList();
    }

    private void evictLowestValueSkill() {
        this.skills.values().stream()
            .min(Comparator.comparingDouble(SkillRecord::successRate)
                .thenComparingLong(SkillRecord::lastUsedAt)
                .thenComparingLong(SkillRecord::createdAt)
                .thenComparing(SkillRecord::name))
            .ifPresent(skill -> this.skills.remove(skill.name()));
    }

    private boolean createsCircularDependency(SkillRecord skill) {
        Map<String, SkillRecord> candidateMap = new LinkedHashMap<>(this.skills);
        candidateMap.put(skill.name(), skill);
        return hasCycle(skill.name(), candidateMap, new LinkedHashSet<>(), new LinkedHashSet<>());
    }

    private boolean hasCycle(String name, Map<String, SkillRecord> candidateMap, Set<String> visiting, Set<String> visited) {
        if (visited.contains(name)) {
            return false;
        }
        if (!visiting.add(name)) {
            return true;
        }
        SkillRecord skill = candidateMap.get(name);
        if (skill != null) {
            for (String dependency : skill.dependencies()) {
                if (candidateMap.containsKey(dependency) && hasCycle(dependency, candidateMap, visiting, visited)) {
                    return true;
                }
            }
        }
        visiting.remove(name);
        visited.add(name);
        return false;
    }

    private void detectCycles(String name, Set<String> visited, Deque<String> stack, List<List<String>> cycles, Set<String> active) {
        if (active.contains(name)) {
            List<String> cycle = new ArrayList<>();
            boolean capture = false;
            for (String entry : stack) {
                if (entry.equals(name)) {
                    capture = true;
                }
                if (capture) {
                    cycle.add(entry);
                }
            }
            cycle.add(name);
            cycles.add(List.copyOf(cycle));
            return;
        }
        if (!visited.add(name)) {
            return;
        }
        active.add(name);
        stack.addLast(name);
        SkillRecord skill = this.skills.get(name);
        if (skill != null) {
            for (String dependency : skill.dependencies()) {
                if (this.skills.containsKey(dependency)) {
                    detectCycles(dependency, visited, stack, cycles, active);
                }
            }
        }
        stack.removeLast();
        active.remove(name);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static String normalizeCode(String code) {
        return code == null ? "" : code.lines()
            .map(String::trim)
            .filter(line -> !line.isBlank() && !line.startsWith("#"))
            .collect(Collectors.joining("\n"));
    }

    private static double codeSimilarity(String left, String right) {
        Set<String> leftTokens = tokenizeCode(left);
        Set<String> rightTokens = tokenizeCode(right);
        if (leftTokens.isEmpty() && rightTokens.isEmpty()) {
            return 1.0D;
        }
        LinkedHashSet<String> intersection = new LinkedHashSet<>(leftTokens);
        intersection.retainAll(rightTokens);
        LinkedHashSet<String> union = new LinkedHashSet<>(leftTokens);
        union.addAll(rightTokens);
        return intersection.size() / (double) Math.max(1, union.size());
    }

    private static Set<String> tokenizeCode(String code) {
        String normalized = normalizeCode(code).replace('=', ' ').replace(':', ' ');
        if (normalized.isBlank()) {
            return Set.of();
        }
        return java.util.Arrays.stream(normalized.split("[^a-z0-9_]+"))
            .filter(token -> token != null && !token.isBlank())
            .collect(Collectors.toCollection(LinkedHashSet::new));
    }
}
