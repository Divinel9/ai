package dev.aicompanion.mod.dialogue.skill;

import dev.aicompanion.mod.dialogue.RegistryLexicon;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;

public final class HumorTracker {
    public static final long HUMOR_REUSE_COOLDOWN_TICKS = 36000L;
    public static final int TOP_HUMOR_COUNT = 3;
    public static final double HUMOR_DISABLE_THRESHOLD = 0.2D;

    private static final String NBT_HUMOR = "HumorStats";
    private static final String NBT_LAST_STATUS = "LastStatus";

    public record HumorStats(String type, int successCount, int failureCount, long lastUsedTick) {
        public HumorStats {
            type = normalize(type);
            successCount = Math.max(0, successCount);
            failureCount = Math.max(0, failureCount);
            lastUsedTick = Math.max(0L, lastUsedTick);
        }

        public double successRate() {
            int total = this.successCount + this.failureCount;
            return total <= 0 ? 0.0D : this.successCount / (double) total;
        }

        public int score() {
            return this.successCount - this.failureCount;
        }
    }

    private final Map<String, HumorStats> humorStats = new LinkedHashMap<>();
    private String lastStatus = "dialogue.humor:idle";

    public void recordReaction(String humorType, boolean positive, long tick) {
        String type = normalize(humorType);
        if (type.isBlank()) {
            return;
        }
        HumorStats existing = this.humorStats.get(type);
        int success = existing == null ? 0 : existing.successCount();
        int failure = existing == null ? 0 : existing.failureCount();
        if (positive) {
            success++;
        } else {
            failure++;
        }
        this.humorStats.put(type, new HumorStats(type, success, failure, tick));
        this.lastStatus = "dialogue.humor:type=" + type + ":rate=" + formatDouble(this.humorStats.get(type).successRate());
    }

    public String detectHumorType(String message, String reply) {
        String normalizedMessage = normalize(message);
        String normalizedReply = normalize(reply);
        if (RegistryLexicon.matchesJokeLaugh(normalizedMessage) || RegistryLexicon.matchesJokeLaugh(normalizedReply)) {
            return "laugh";
        }
        if (RegistryLexicon.matchesJokeKill(normalizedMessage) || RegistryLexicon.matchesJokeKill(normalizedReply)) {
            return "combat";
        }
        if (normalizedReply.contains("banter") || normalizedReply.contains("mischief")) {
            return "banter";
        }
        return "";
    }

    public boolean shouldReuse(String humorType, long tick) {
        HumorStats stats = this.humorStats.get(normalize(humorType));
        if (stats == null) {
            return false;
        }
        boolean top = topHumorTypes().contains(stats.type());
        boolean cooldownReady = tick - stats.lastUsedTick() >= HUMOR_REUSE_COOLDOWN_TICKS;
        return top && cooldownReady && stats.successRate() > HUMOR_DISABLE_THRESHOLD;
    }

    public boolean isDisabled(String humorType) {
        HumorStats stats = this.humorStats.get(normalize(humorType));
        return stats != null && (stats.successCount() + stats.failureCount()) >= TOP_HUMOR_COUNT && stats.successRate() <= HUMOR_DISABLE_THRESHOLD;
    }

    public List<String> topHumorTypes() {
        return this.humorStats.values().stream()
            .filter(stats -> !isDisabled(stats.type()))
            .sorted(Comparator.comparingInt(HumorStats::score).reversed().thenComparingDouble(HumorStats::successRate).reversed())
            .limit(TOP_HUMOR_COUNT)
            .map(HumorStats::type)
            .toList();
    }

    public double averageSuccessRate() {
        return this.humorStats.isEmpty()
            ? 0.0D
            : this.humorStats.values().stream().mapToDouble(HumorStats::successRate).average().orElse(0.0D);
    }

    public String lastStatus() {
        return this.lastStatus;
    }

    public void writeNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        NbtList humorList = new NbtList();
        for (HumorStats stats : this.humorStats.values()) {
            NbtCompound entry = new NbtCompound();
            entry.putString("Type", stats.type());
            entry.putInt("SuccessCount", stats.successCount());
            entry.putInt("FailureCount", stats.failureCount());
            entry.putLong("LastUsedTick", stats.lastUsedTick());
            humorList.add(entry);
        }
        nbt.put(NBT_HUMOR, humorList);
        nbt.putString(NBT_LAST_STATUS, this.lastStatus);
    }

    public void readNbt(NbtCompound nbt) {
        this.humorStats.clear();
        if (nbt == null) {
            return;
        }
        if (nbt.contains(NBT_HUMOR, NbtElement.LIST_TYPE)) {
            NbtList humorList = nbt.getList(NBT_HUMOR, NbtElement.COMPOUND_TYPE);
            for (int index = 0; index < humorList.size(); index++) {
                NbtCompound entry = humorList.getCompound(index);
                HumorStats stats = new HumorStats(
                    entry.getString("Type"),
                    entry.getInt("SuccessCount"),
                    entry.getInt("FailureCount"),
                    entry.getLong("LastUsedTick")
                );
                this.humorStats.put(stats.type(), stats);
            }
        }
        this.lastStatus = nbt.contains(NBT_LAST_STATUS) ? normalize(nbt.getString(NBT_LAST_STATUS)) : "dialogue.humor:idle";
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static String formatDouble(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }
}
