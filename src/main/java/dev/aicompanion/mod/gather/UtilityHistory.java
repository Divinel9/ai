package dev.aicompanion.mod.gather;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

final class UtilityHistory {
    static final int MAX_HISTORY = 64;

    record HistoryEntry(String system, String action, long tick) {}

    private final Deque<HistoryEntry> entries = new ArrayDeque<>();
    private final Map<String, Integer> countsBySystem = new LinkedHashMap<>();
    private final Map<String, Integer> countsByAction = new LinkedHashMap<>();

    void record(String action) {
        record("utility", action, 0L);
    }

    void record(String system, String action, long tick) {
        if (this.entries.size() >= MAX_HISTORY) {
            HistoryEntry removed = this.entries.removeFirst();
            decrementSystemCount(removed.system());
            decrementActionCount(removed.action());
        }
        HistoryEntry entry = new HistoryEntry(normalize(system), normalize(action), Math.max(0L, tick));
        this.entries.addLast(entry);
        this.countsBySystem.merge(entry.system(), 1, Integer::sum);
        this.countsByAction.merge(entry.action(), 1, Integer::sum);
    }

    String lastAction() {
        return this.entries.isEmpty() ? "utility" : this.entries.getLast().action();
    }

    String emitCode() {
        return "utility:history:size=" + this.entries.size();
    }

    String emitDetailedCode() {
        HistoryEntry latest = this.entries.peekLast();
        return "utility:history:size="
            + this.entries.size()
            + ":latest="
            + lastAction()
            + ":system="
            + (latest == null ? "utility" : latest.system())
            + ":latest_tick="
            + latestTick()
            + ":action_count="
            + latestActionCount()
            + ":routes="
            + this.countsBySystem.size();
    }

    long latestTick() {
        return this.entries.isEmpty() ? 0L : Math.max(0L, this.entries.getLast().tick());
    }

    int latestActionCount() {
        return this.countsByAction.getOrDefault(lastAction(), 0);
    }

    Map<String, Integer> snapshotCounts() {
        return Map.copyOf(this.countsBySystem);
    }

    private void decrementSystemCount(String system) {
        if (system == null || system.isBlank()) {
            return;
        }
        int next = this.countsBySystem.getOrDefault(system, 0) - 1;
        if (next <= 0) {
            this.countsBySystem.remove(system);
        } else {
            this.countsBySystem.put(system, next);
        }
    }

    private void decrementActionCount(String action) {
        if (action == null || action.isBlank()) {
            return;
        }
        int next = this.countsByAction.getOrDefault(action, 0) - 1;
        if (next <= 0) {
            this.countsByAction.remove(action);
        } else {
            this.countsByAction.put(action, next);
        }
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "utility" : value.toLowerCase(Locale.ROOT);
    }
}
