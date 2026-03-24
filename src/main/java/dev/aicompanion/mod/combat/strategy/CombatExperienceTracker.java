package dev.aicompanion.mod.combat.strategy;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.util.math.BlockPos;

public final class CombatExperienceTracker {
    public static final int MAX_DEATH_RECORDS = 30;
    public static final double CAUTION_INCREASE_PER_DEATH = 0.2D;
    public static final double MAX_CAUTION_LEVEL = 1.0D;
    public static final int DEATH_HOTSPOT_RADIUS = 10;
    public static final int DEATH_HOTSPOT_MIN_COUNT = 2;

    private final List<CombatRecord> records = new ArrayList<>();
    private final List<DeathRecord> deathRecords = new ArrayList<>();
    private final Map<String, Integer> deathsByEnemy = new HashMap<>();
    private final Map<String, Integer> killsByEnemy = new HashMap<>();
    private int totalKills;

    public void recordCombat(String mobType, boolean won, int damageDealt, int damageTaken) {
        this.records.add(new CombatRecord(mobType == null ? "unknown" : mobType, won, damageDealt, damageTaken));
    }

    public List<CombatRecord> records() {
        return List.copyOf(this.records);
    }

    public void recordDeath(String causeEntity, double healthAtDeath, BlockPos deathPos) {
        String normalized = causeEntity == null || causeEntity.isBlank() ? "unknown" : causeEntity.toLowerCase();
        this.deathRecords.add(new DeathRecord(normalized, healthAtDeath, deathPos == null ? BlockPos.ORIGIN : deathPos.toImmutable()));
        while (this.deathRecords.size() > MAX_DEATH_RECORDS) {
            DeathRecord removed = this.deathRecords.remove(0);
            this.deathsByEnemy.computeIfPresent(removed.causeEntity(), (key, value) -> Math.max(0, value - 1));
        }
        this.deathsByEnemy.merge(normalized, 1, Integer::sum);
    }

    public double getLearnedCaution(String enemyType) {
        String normalized = enemyType == null || enemyType.isBlank() ? "unknown" : enemyType.toLowerCase();
        int count = this.deathsByEnemy.getOrDefault(normalized, 0);
        return Math.min(MAX_CAUTION_LEVEL, count * CAUTION_INCREASE_PER_DEATH);
    }

    public boolean isDeathHotspot(BlockPos pos) {
        if (pos == null) {
            return false;
        }
        int nearbyDeaths = 0;
        for (DeathRecord record : this.deathRecords) {
            if (record.position().isWithinDistance(pos, DEATH_HOTSPOT_RADIUS)) {
                nearbyDeaths++;
                if (nearbyDeaths >= DEATH_HOTSPOT_MIN_COUNT) {
                    return true;
                }
            }
        }
        return false;
    }

    public void recordKill(String enemyType) {
        String normalized = enemyType == null || enemyType.isBlank() ? "unknown" : enemyType.toLowerCase();
        this.killsByEnemy.merge(normalized, 1, Integer::sum);
        this.totalKills++;
    }

    public int getKillCount(String enemyType) {
        String normalized = enemyType == null || enemyType.isBlank() ? "unknown" : enemyType.toLowerCase();
        return this.killsByEnemy.getOrDefault(normalized, 0);
    }

    public String getMostKilledType() {
        return this.killsByEnemy.entrySet().stream()
            .max(Map.Entry.<String, Integer>comparingByValue()
                .thenComparing(Map.Entry.comparingByKey(Comparator.naturalOrder())))
            .map(Map.Entry::getKey)
            .orElse("unknown");
    }

    public int getTotalKills() {
        return this.totalKills;
    }

    public record CombatRecord(String mobType, boolean won, int damageDealt, int damageTaken) {
    }

    public record DeathRecord(String causeEntity, double healthAtDeath, BlockPos position) {
    }
}
