package dev.aicompanion.mod.dialogue.skill;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class SkillVersionManager {
    public static final int MAX_VERSION_HISTORY = 3;
    private final Map<String, Deque<Skill>> versionHistory = new LinkedHashMap<>();

    public void record(Skill skill) {
        if (skill == null || skill.getName().isBlank()) {
            return;
        }
        Deque<Skill> history = this.versionHistory.computeIfAbsent(skill.getName(), key -> new ArrayDeque<>());
        if (!history.isEmpty() && history.peekFirst().getVersion() == skill.getVersion()) {
            return;
        }
        history.addFirst(skill);
        while (history.size() > MAX_VERSION_HISTORY) {
            history.removeLast();
        }
    }

    public int latestVersion(String skillName) {
        Deque<Skill> history = this.versionHistory.get(skillName);
        return history == null || history.isEmpty() ? 0 : history.peekFirst().getVersion();
    }

    public Skill rollback(String skillName) {
        Deque<Skill> history = this.versionHistory.get(skillName);
        if (history == null || history.size() < 2) {
            return null;
        }
        history.removeFirst();
        return history.peekFirst();
    }

    public List<Skill> history(String skillName) {
        Deque<Skill> history = this.versionHistory.get(skillName);
        return history == null ? List.of() : List.copyOf(history);
    }

    public Map<String, Integer> snapshot() {
        Map<String, Integer> snapshot = new LinkedHashMap<>();
        this.versionHistory.forEach((name, history) -> snapshot.put(name, history.isEmpty() ? 0 : history.peekFirst().getVersion()));
        return snapshot;
    }
}
