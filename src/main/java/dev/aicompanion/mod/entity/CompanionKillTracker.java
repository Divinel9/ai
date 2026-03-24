package dev.aicompanion.mod.entity;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class CompanionKillTracker {
    private final Map<String, Integer> kills = new LinkedHashMap<>();

    public void record(String mobType) {
        if (mobType == null) return;
        this.kills.merge(mobType, 1, Integer::sum);
    }

    public int getCount(String mobType) {
        return this.kills.getOrDefault(mobType, 0);
    }

    public int totalKills() {
        return this.kills.values().stream().mapToInt(Integer::intValue).sum();
    }

    public Map<String, Integer> snapshot() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(this.kills));
    }

    public int uniqueTypes() {
        return this.kills.size();
    }

    public void clear() {
        this.kills.clear();
    }
}
