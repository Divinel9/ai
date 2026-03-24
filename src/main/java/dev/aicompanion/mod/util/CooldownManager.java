package dev.aicompanion.mod.util;

import java.util.LinkedHashMap;
import java.util.Map;

public final class CooldownManager {
    private final Map<String, Integer> cooldowns = new LinkedHashMap<>();

    public void set(String key, int ticks) {
        this.cooldowns.put(key, Math.max(0, ticks));
    }

    public void tick() {
        this.cooldowns.replaceAll((key, value) -> Math.max(0, value - 1));
    }

    public boolean isReady(String key) {
        return this.cooldowns.getOrDefault(key, 0) <= 0;
    }

    public int remaining(String key) {
        return this.cooldowns.getOrDefault(key, 0);
    }
}
