package dev.aicompanion.mod.relationship;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;

public final class RelationshipStatsTracker {
    static final String STAT_TOTAL_CONVERSATIONS = "stat.conversations";
    static final String STAT_TOTAL_COMBATS = "stat.combats";
    static final String STAT_TOTAL_GIFTS = "stat.gifts";
    private static final String NBT_KEY_STATS = "relationship_stats";

    private final Map<String, Double> stats = new LinkedHashMap<>();

    public void trackStat(String statType, double value) {
        if (statType == null || statType.isBlank()) {
            return;
        }
        this.stats.put(statType, this.stats.getOrDefault(statType, 0.0D) + value);
    }

    public double getStat(String statType) {
        return this.stats.getOrDefault(statType, 0.0D);
    }

    public void recordConversation() {
        trackStat(STAT_TOTAL_CONVERSATIONS, 1.0D);
    }

    public void recordCombat() {
        trackStat(STAT_TOTAL_COMBATS, 1.0D);
    }

    public void recordGift() {
        trackStat(STAT_TOTAL_GIFTS, 1.0D);
    }

    public String generateStatsSummary() {
        return STAT_TOTAL_CONVERSATIONS + "=" + getStat(STAT_TOTAL_CONVERSATIONS)
            + "|" + STAT_TOTAL_COMBATS + "=" + getStat(STAT_TOTAL_COMBATS)
            + "|" + STAT_TOTAL_GIFTS + "=" + getStat(STAT_TOTAL_GIFTS);
    }

    public String generateStatusCode() {
        return "relationship:stats:conversations="
            + Math.round(getStat(STAT_TOTAL_CONVERSATIONS))
            + ":combats="
            + Math.round(getStat(STAT_TOTAL_COMBATS))
            + ":gifts="
            + Math.round(getStat(STAT_TOTAL_GIFTS));
    }

    public void writeNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        NbtCompound statsNbt = new NbtCompound();
        this.stats.forEach(statsNbt::putDouble);
        nbt.put(NBT_KEY_STATS, statsNbt);
    }

    public void readNbt(NbtCompound nbt) {
        this.stats.clear();
        if (nbt == null || !nbt.contains(NBT_KEY_STATS)) {
            return;
        }
        NbtCompound statsNbt = nbt.getCompound(NBT_KEY_STATS);
        for (String key : statsNbt.getKeys()) {
            this.stats.put(key, statsNbt.getDouble(key));
        }
    }
}
