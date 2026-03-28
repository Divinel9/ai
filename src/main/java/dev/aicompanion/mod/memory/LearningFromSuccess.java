package dev.aicompanion.mod.memory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import dev.aicompanion.mod.AiCompanionMod;

public final class LearningFromSuccess {
    public static final int MAX_SUCCESS_PATTERNS = 128;
    public static final float REINFORCEMENT_BOOST = 0.15F;
    public static final float MAX_REINFORCEMENT = 1.0F;
    public static final int SHAREABLE_THRESHOLD = 5;

    private static final String PATTERNS_KEY = "SuccessPatterns";
    private static final String ACTION_KEY = "Action";
    private static final String CONTEXT_KEY = "Context";
    private static final String COUNT_KEY = "Count";
    private static final String REINFORCEMENT_KEY = "Reinforcement";
    private static final String LAST_SUCCESS_TICK_KEY = "LastSuccessTick";
    private static final String Y_COORDINATE_KEY = "YCoordinate";
    private static final String DETAIL_KEY = "Detail";

    private final Map<String, SuccessRecord> patterns = new LinkedHashMap<>();
    private String lastStatus = "learning.success:idle";

    public void recordSuccess(String action, String context, int yCoordinate, String detail, long gameTick) {
        try {
            String key = buildKey(action, context);
            if (key.isBlank()) {
                this.lastStatus = "learning.success:skip_blank_key";
                return;
            }
            SuccessRecord existing = this.patterns.get(key);
            int newCount = existing != null ? existing.count + 1 : 1;
            float reinforcement = existing != null
                ? Math.min(MAX_REINFORCEMENT, existing.reinforcement + REINFORCEMENT_BOOST)
                : REINFORCEMENT_BOOST;
            int bestY = existing != null && existing.yCoordinate != 0 ? existing.yCoordinate : yCoordinate;
            String bestDetail = detail != null && !detail.isBlank() ? detail : (existing != null ? existing.detail : "");
            this.patterns.put(key, new SuccessRecord(action, context, newCount, reinforcement, gameTick, bestY, bestDetail));
            while (this.patterns.size() > MAX_SUCCESS_PATTERNS) {
                String oldest = this.patterns.keySet().iterator().next();
                this.patterns.remove(oldest);
            }
            this.lastStatus = "learning.success:recorded=" + key + ":count=" + newCount;
        } catch (Exception e) {
            this.lastStatus = "learning.success:error=" + e.getMessage();
        }
    }

    public float getReinforcementLevel(String action, String context) {
        try {
            String key = buildKey(action, context);
            SuccessRecord record = this.patterns.get(key);
            return record != null ? record.reinforcement : 0.0F;
        } catch (Exception e) {
            return 0.0F;
        }
    }

    public int getSuccessCount(String action, String context) {
        try {
            String key = buildKey(action, context);
            SuccessRecord record = this.patterns.get(key);
            return record != null ? record.count : 0;
        } catch (Exception e) {
            return 0;
        }
    }

    public Optional<Integer> getLearnedYCoordinate(String action, String context) {
        try {
            String key = buildKey(action, context);
            SuccessRecord record = this.patterns.get(key);
            if (record != null && record.yCoordinate != 0) {
                return Optional.of(record.yCoordinate);
            }
            return Optional.empty();
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    public boolean isShareableInDialogue(String action, String context) {
        try {
            String key = buildKey(action, context);
            SuccessRecord record = this.patterns.get(key);
            return record != null && record.count >= SHAREABLE_THRESHOLD;
        } catch (Exception e) {
            return false;
        }
    }

    public List<String> getShareableStrategies() {
        List<String> strategies = new ArrayList<>();
        try {
            for (Map.Entry<String, SuccessRecord> entry : this.patterns.entrySet()) {
                SuccessRecord record = entry.getValue();
                if (record.count >= SHAREABLE_THRESHOLD && !record.detail.isBlank()) {
                    strategies.add(record.action + ": " + record.detail);
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[LearningFromSuccess] Swallowed exception", e); // return empty list
        }
        return strategies;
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
        for (SuccessRecord record : this.patterns.values()) {
            NbtCompound entry = new NbtCompound();
            entry.putString(ACTION_KEY, record.action);
            entry.putString(CONTEXT_KEY, record.context);
            entry.putInt(COUNT_KEY, record.count);
            entry.putFloat(REINFORCEMENT_KEY, record.reinforcement);
            entry.putLong(LAST_SUCCESS_TICK_KEY, record.lastSuccessTick);
            entry.putInt(Y_COORDINATE_KEY, record.yCoordinate);
            entry.putString(DETAIL_KEY, record.detail);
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
            for (int i = 0; i < list.size() && i < MAX_SUCCESS_PATTERNS; i++) {
                NbtCompound entry = list.getCompound(i);
                String action = entry.getString(ACTION_KEY);
                String context = entry.getString(CONTEXT_KEY);
                String key = buildKey(action, context);
                if (!key.isBlank()) {
                    this.patterns.put(key, new SuccessRecord(
                        action,
                        context,
                        entry.getInt(COUNT_KEY),
                        entry.getFloat(REINFORCEMENT_KEY),
                        entry.getLong(LAST_SUCCESS_TICK_KEY),
                        entry.getInt(Y_COORDINATE_KEY),
                        entry.getString(DETAIL_KEY)
                    ));
                }
            }
        } catch (Exception e) {
            this.lastStatus = "learning.success:load_error=" + e.getMessage();
        }
    }

    private static String buildKey(String action, String context) {
        String a = action == null ? "" : action.trim().toLowerCase(Locale.ROOT);
        String c = context == null ? "" : context.trim().toLowerCase(Locale.ROOT);
        if (a.isBlank()) {
            return "";
        }
        return c.isBlank() ? a : a + ":" + c;
    }

    private record SuccessRecord(
        String action,
        String context,
        int count,
        float reinforcement,
        long lastSuccessTick,
        int yCoordinate,
        String detail
    ) {}
}
