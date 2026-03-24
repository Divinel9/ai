package dev.aicompanion.mod.task.tag;

import dev.aicompanion.mod.task.CompanionTask;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class TaskTagManager {
    private static final int MAX_TAGS_PER_TASK = 5;
    private static final int TAG_MAX_LENGTH = 20;
    private final Map<String, List<CompanionTask>> tasksByTag = new LinkedHashMap<>();

    public void addTag(String tag, CompanionTask task) {
        if (tag == null || tag.isBlank() || task == null) {
            return;
        }
        String normalized = normalize(tag);
        List<CompanionTask> tasks = this.tasksByTag.computeIfAbsent(normalized, ignored -> new ArrayList<>());
        if (tasks.size() < MAX_TAGS_PER_TASK && tasks.stream().noneMatch(existing -> existing.id().equals(task.id()))) {
            tasks.add(task);
        }
    }

    public List<CompanionTask> getByTag(String tag) {
        return List.copyOf(this.tasksByTag.getOrDefault(normalize(tag), List.of()));
    }

    private String normalize(String tag) {
        String normalized = tag == null ? "" : tag.trim().toLowerCase(java.util.Locale.ROOT);
        if (normalized.length() > TAG_MAX_LENGTH) {
            return normalized.substring(0, TAG_MAX_LENGTH);
        }
        return normalized;
    }
}
