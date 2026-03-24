package dev.aicompanion.mod.task.skill;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public final class SkillVersionManager {
    public static final int MAX_VERSIONS_PER_SKILL = 10;

    private final SkillRegistry registry;

    public SkillVersionManager(SkillRegistry registry) {
        this.registry = registry;
    }

    public List<SkillRecord> getHistory(String name) {
        return this.registry == null ? List.of() : this.registry.history(name);
    }

    public SkillRecord update(String name, String newCode) {
        if (this.registry == null || name == null || name.isBlank()) {
            return null;
        }
        SkillRecord current = this.registry.get(name);
        if (current == null) {
            return null;
        }
        List<SkillRecord> history = new ArrayList<>(this.registry.history(name));
        history.add(current);
        SkillRecord updated = current.withNewVersion(newCode);
        this.registry.register(updated);
        this.registry.replaceHistory(name, history);
        pruneOldVersions(name);
        return updated;
    }

    public SkillRecord rollback(String name, int targetVersion) {
        if (this.registry == null || name == null || name.isBlank()) {
            return null;
        }
        SkillRecord current = this.registry.get(name);
        List<SkillRecord> candidates = new ArrayList<>(this.registry.history(name));
        if (current != null) {
            candidates.add(current);
        }
        SkillRecord target = candidates.stream()
            .filter(skill -> skill.version() == targetVersion)
            .max(Comparator.comparingLong(SkillRecord::createdAt))
            .orElseThrow(() -> new IllegalArgumentException("skill.rollback:missing_version:name=" + name + ":version=" + targetVersion));
        SkillRecord restored = new SkillRecord(
            target.name(),
            target.description(),
            target.code(),
            target.parameters(),
            target.successRate(),
            target.version(),
            target.createdAt(),
            System.currentTimeMillis(),
            target.category(),
            target.tags(),
            target.dependencies()
        );
        this.registry.register(restored);
        return restored;
    }

    public String diff(String name, int v1, int v2) {
        List<SkillRecord> history = new ArrayList<>(getHistory(name));
        SkillRecord current = this.registry == null ? null : this.registry.get(name);
        if (current != null) {
            history.add(current);
        }
        SkillRecord left = history.stream().filter(skill -> skill.version() == v1).findFirst().orElse(null);
        SkillRecord right = history.stream().filter(skill -> skill.version() == v2).findFirst().orElse(null);
        if (left == null || right == null) {
            return "skill.diff:missing_version";
        }
        List<String> leftLines = left.code().lines().map(String::trim).toList();
        List<String> rightLines = right.code().lines().map(String::trim).toList();
        StringBuilder builder = new StringBuilder();
        int max = Math.max(leftLines.size(), rightLines.size());
        for (int index = 0; index < max; index++) {
            String leftLine = index < leftLines.size() ? leftLines.get(index) : null;
            String rightLine = index < rightLines.size() ? rightLines.get(index) : null;
            if (Objects.equals(leftLine, rightLine)) {
                if (leftLine != null) {
                    builder.append(" ").append(leftLine).append('\n');
                }
                continue;
            }
            if (leftLine != null) {
                builder.append("-").append(leftLine).append('\n');
            }
            if (rightLine != null) {
                builder.append("+").append(rightLine).append('\n');
            }
        }
        return builder.toString().trim();
    }

    public void pruneOldVersions(String name) {
        if (this.registry == null || name == null || name.isBlank()) {
            return;
        }
        List<SkillRecord> history = new ArrayList<>(this.registry.history(name));
        history.sort(Comparator.comparingLong(SkillRecord::createdAt).thenComparingInt(SkillRecord::version));
        while (history.size() > MAX_VERSIONS_PER_SKILL) {
            history.remove(0);
        }
        this.registry.replaceHistory(name, history);
    }
}
