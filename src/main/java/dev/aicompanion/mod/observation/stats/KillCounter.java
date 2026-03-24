package dev.aicompanion.mod.observation.stats;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public final class KillCounter {
    public static final int MILESTONE_INTERVAL = 10;
    private static final int RUN_INTERVAL = 60;
    private static final int OFFSET = 10;
    private final Map<String, Integer> kills = new HashMap<>();
    private int killStreak;

    public Optional<String> recordKill(String mobType) {
        if (mobType == null || mobType.isBlank()) {
            return Optional.empty();
        }
        this.killStreak++;
        int total = this.kills.merge(mobType, 1, Integer::sum);
        return total % MILESTONE_INTERVAL == 0
            ? Optional.of("observation:kill_milestone:type=" + mobType + ":total=" + total)
            : Optional.empty();
    }

    public int getKillCount(String mobType) {
        return mobType == null ? 0 : this.kills.getOrDefault(mobType, 0);
    }

    public int getTotalKills() {
        return this.kills.values().stream().mapToInt(Integer::intValue).sum();
    }

    public String getMostKilled() {
        return this.kills.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse("");
    }

    public int getKillStreak() {
        return this.killStreak;
    }

    public void resetStreak() {
        this.killStreak = 0;
    }

    public boolean shouldRun(long tick) {
        return Math.floorMod(tick - OFFSET, RUN_INTERVAL) == 0L;
    }
}
