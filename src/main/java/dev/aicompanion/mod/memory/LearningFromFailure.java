package dev.aicompanion.mod.memory;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;

public final class LearningFromFailure {
    public static final int MAX_FAILURE_PATTERNS = 128;
    public static final int STRATEGY_CHANGE_THRESHOLD = 3;
    public static final float INITIAL_PENALTY = 1.0F;
    public static final float DIMINISH_FACTOR = 0.7F;
    public static final float MIN_PENALTY = 0.05F;
    public static final long DECAY_INTERVAL_TICKS = 72000L;

    private static final String PATTERNS_KEY = "FailurePatterns";
    private static final String MOB_TYPE_KEY = "MobType";
    private static final String ACTION_KEY = "Action";
    private static final String RESULT_KEY = "Result";
    private static final String COUNT_KEY = "Count";
    private static final String PENALTY_KEY = "Penalty";
    private static final String LAST_FAIL_TICK_KEY = "LastFailTick";
    private static final String STRATEGY_KEY = "Strategy";

    private final Map<String, FailureRecord> patterns = new LinkedHashMap<>();
    private String lastStatus = "learning.failure:idle";

    public void recordFailure(String mobType, String action, String result, long gameTick) {
        try {
            String key = buildKey(mobType, action);
            if (key.isBlank()) {
                this.lastStatus = "learning.failure:skip_blank_key";
                return;
            }
            FailureRecord existing = this.patterns.getOrDefault(key, new FailureRecord(mobType, action, result, 0, INITIAL_PENALTY, 0L, ""));
            float newPenalty = Math.max(MIN_PENALTY, existing.penalty * DIMINISH_FACTOR);
            int newCount = existing.count + 1;
            String strategy = existing.strategy;
            if (newCount >= STRATEGY_CHANGE_THRESHOLD && strategy.isBlank()) {
                strategy = deriveStrategy(mobType, action);
            }
            this.patterns.put(key, new FailureRecord(mobType, action, result, newCount, newPenalty, gameTick, strategy));
            while (this.patterns.size() > MAX_FAILURE_PATTERNS) {
                String oldest = this.patterns.keySet().iterator().next();
                this.patterns.remove(oldest);
            }
            this.lastStatus = "learning.failure:recorded=" + key + ":count=" + newCount;
        } catch (Exception e) {
            this.lastStatus = "learning.failure:error=" + e.getMessage();
        }
    }

    public boolean shouldChangeStrategy(String mobType, String action) {
        try {
            String key = buildKey(mobType, action);
            FailureRecord record = this.patterns.get(key);
            return record != null && record.count >= STRATEGY_CHANGE_THRESHOLD;
        } catch (Exception e) {
            return false;
        }
    }

    public Optional<String> getLearnedStrategy(String mobType, String action) {
        try {
            String key = buildKey(mobType, action);
            FailureRecord record = this.patterns.get(key);
            if (record != null && !record.strategy.isBlank()) {
                return Optional.of(record.strategy);
            }
            return Optional.empty();
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    public int getFailureCount(String mobType, String action) {
        try {
            String key = buildKey(mobType, action);
            FailureRecord record = this.patterns.get(key);
            return record != null ? record.count : 0;
        } catch (Exception e) {
            return 0;
        }
    }

    public float getCurrentPenalty(String mobType, String action) {
        try {
            String key = buildKey(mobType, action);
            FailureRecord record = this.patterns.get(key);
            return record != null ? record.penalty : INITIAL_PENALTY;
        } catch (Exception e) {
            return INITIAL_PENALTY;
        }
    }

    public void decayOldFailures(long currentTick) {
        try {
            this.patterns.entrySet().removeIf(entry -> {
                FailureRecord r = entry.getValue();
                return currentTick - r.lastFailTick > DECAY_INTERVAL_TICKS * 10;
            });
            this.lastStatus = "learning.failure:decay_applied:size=" + this.patterns.size();
        } catch (Exception e) {
            this.lastStatus = "learning.failure:decay_error=" + e.getMessage();
        }
    }

    public String lastStatus() {
        return this.lastStatus;
    }

    public int totalPatterns() {
        return this.patterns.size();
    }

    public NbtCompound toNbt() {
        NbtCompound nbt = new NbtCompound();
        NbtList list = new NbtList();
        for (FailureRecord record : this.patterns.values()) {
            NbtCompound entry = new NbtCompound();
            entry.putString(MOB_TYPE_KEY, record.mobType);
            entry.putString(ACTION_KEY, record.action);
            entry.putString(RESULT_KEY, record.result);
            entry.putInt(COUNT_KEY, record.count);
            entry.putFloat(PENALTY_KEY, record.penalty);
            entry.putLong(LAST_FAIL_TICK_KEY, record.lastFailTick);
            entry.putString(STRATEGY_KEY, record.strategy);
            list.add(entry);
        }
        nbt.put(PATTERNS_KEY, list);
        return nbt;
    }

    public void loadNbt(NbtCompound nbt) {
        try {
            this.patterns.clear();
            if (!nbt.contains(PATTERNS_KEY, NbtElement.LIST_TYPE)) {
                return;
            }
            NbtList list = nbt.getList(PATTERNS_KEY, NbtElement.COMPOUND_TYPE);
            for (int i = 0; i < list.size() && i < MAX_FAILURE_PATTERNS; i++) {
                NbtCompound entry = list.getCompound(i);
                String mobType = entry.getString(MOB_TYPE_KEY);
                String action = entry.getString(ACTION_KEY);
                String key = buildKey(mobType, action);
                if (!key.isBlank()) {
                    this.patterns.put(key, new FailureRecord(
                        mobType,
                        action,
                        entry.getString(RESULT_KEY),
                        entry.getInt(COUNT_KEY),
                        entry.getFloat(PENALTY_KEY),
                        entry.getLong(LAST_FAIL_TICK_KEY),
                        entry.getString(STRATEGY_KEY)
                    ));
                }
            }
        } catch (Exception e) {
            this.lastStatus = "learning.failure:load_error=" + e.getMessage();
        }
    }

    private static String buildKey(String mobType, String action) {
        String m = mobType == null ? "" : mobType.trim().toLowerCase(Locale.ROOT);
        String a = action == null ? "" : action.trim().toLowerCase(Locale.ROOT);
        if (m.isBlank() && a.isBlank()) {
            return "";
        }
        return m + ":" + a;
    }

    private static String deriveStrategy(String mobType, String action) {
        if (mobType == null) {
            return "avoid_action";
        }
        String lower = mobType.toLowerCase(Locale.ROOT);
        if (lower.contains("creeper")) {
            return "keep_distance";
        }
        if (lower.contains("skeleton")) {
            return "close_gap_fast";
        }
        if (lower.contains("enderman")) {
            return "avoid_eye_contact";
        }
        if (lower.contains("witch")) {
            return "rush_attack";
        }
        return "cautious_approach";
    }

    private record FailureRecord(
        String mobType,
        String action,
        String result,
        int count,
        float penalty,
        long lastFailTick,
        String strategy
    ) {}
}
