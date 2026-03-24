package dev.aicompanion.mod.memory;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;

public final class BehaviorPatternLearner {
    public static final int TIME_SLOTS = 6;
    public static final long SLOT_TICKS = 4000L;
    public static final int MIN_OBSERVATIONS = 3;
    public static final float PREDICTION_CONFIDENCE_MIN = 0.5F;
    public static final int MAX_ACTIVITIES = 32;

    private static final String PATTERNS_KEY = "BehaviorPatterns";
    private static final String SLOT_KEY = "Slot";
    private static final String ACTIVITY_KEY = "Activity";
    private static final String COUNT_KEY = "Count";

    private final Map<Integer, Map<String, Integer>> slotActivityCounts = new LinkedHashMap<>();
    private String lastPrediction = "";
    private String lastStatus = "behavior.pattern:idle";

    public void observeActivity(String activity, long gameTick) {
        try {
            if (activity == null || activity.isBlank()) {
                return;
            }
            int slot = timeSlot(gameTick);
            String normalized = activity.trim().toLowerCase(Locale.ROOT);
            Map<String, Integer> counts = this.slotActivityCounts.computeIfAbsent(slot, k -> new LinkedHashMap<>());
            counts.merge(normalized, 1, Integer::sum);
            while (counts.size() > MAX_ACTIVITIES) {
                String leastFrequent = counts.entrySet().stream()
                    .min(Map.Entry.comparingByValue())
                    .map(Map.Entry::getKey)
                    .orElse(null);
                if (leastFrequent != null) {
                    counts.remove(leastFrequent);
                }
            }
            this.lastStatus = "behavior.pattern:observed=" + normalized + ":slot=" + slot;
        } catch (Exception e) {
            this.lastStatus = "behavior.pattern:error=" + e.getMessage();
        }
    }

    public Optional<String> predictNextActivity(long gameTick) {
        try {
            int slot = timeSlot(gameTick);
            Map<String, Integer> counts = this.slotActivityCounts.get(slot);
            if (counts == null || counts.isEmpty()) {
                return Optional.empty();
            }
            int total = counts.values().stream().mapToInt(Integer::intValue).sum();
            if (total < MIN_OBSERVATIONS) {
                return Optional.empty();
            }
            Map.Entry<String, Integer> best = counts.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .orElse(null);
            if (best == null) {
                return Optional.empty();
            }
            float confidence = (float) best.getValue() / total;
            if (confidence < PREDICTION_CONFIDENCE_MIN) {
                return Optional.empty();
            }
            this.lastPrediction = best.getKey();
            this.lastStatus = "behavior.pattern:predicted=" + best.getKey() + ":confidence=" + String.format("%.2f", confidence);
            return Optional.of(best.getKey());
        } catch (Exception e) {
            this.lastStatus = "behavior.pattern:predict_error=" + e.getMessage();
            return Optional.empty();
        }
    }

    public Optional<String> suggestPreparation(long gameTick) {
        try {
            Optional<String> prediction = predictNextActivity(gameTick);
            if (prediction.isEmpty()) {
                return Optional.empty();
            }
            String activity = prediction.get();
            String preparation = switch (activity) {
                case "mining", "gather" -> "Equip pickaxe and torches";
                case "farming", "harvest" -> "Equip hoe and seeds";
                case "combat", "fighting" -> "Equip sword and shield";
                case "building" -> "Gather building materials";
                case "exploring", "exploration" -> "Prepare food and compass";
                case "trading" -> "Collect tradeable items";
                default -> null;
            };
            return Optional.ofNullable(preparation);
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    public boolean hasScheduleChanged(String currentActivity, long gameTick) {
        try {
            Optional<String> predicted = predictNextActivity(gameTick);
            if (predicted.isEmpty()) {
                return false;
            }
            String normalized = currentActivity == null ? "" : currentActivity.trim().toLowerCase(Locale.ROOT);
            return !predicted.get().equals(normalized);
        } catch (Exception e) {
            return false;
        }
    }

    public String lastPrediction() {
        return this.lastPrediction;
    }

    public String lastStatus() {
        return this.lastStatus;
    }

    public NbtCompound toNbt() {
        NbtCompound nbt = new NbtCompound();
        NbtList list = new NbtList();
        for (Map.Entry<Integer, Map<String, Integer>> slotEntry : this.slotActivityCounts.entrySet()) {
            for (Map.Entry<String, Integer> actEntry : slotEntry.getValue().entrySet()) {
                NbtCompound entry = new NbtCompound();
                entry.putInt(SLOT_KEY, slotEntry.getKey());
                entry.putString(ACTIVITY_KEY, actEntry.getKey());
                entry.putInt(COUNT_KEY, actEntry.getValue());
                list.add(entry);
            }
        }
        nbt.put(PATTERNS_KEY, list);
        return nbt;
    }

    public void loadNbt(NbtCompound nbt) {
        try {
            this.slotActivityCounts.clear();
            if (!nbt.contains(PATTERNS_KEY, NbtElement.LIST_TYPE)) {
                return;
            }
            NbtList list = nbt.getList(PATTERNS_KEY, NbtElement.COMPOUND_TYPE);
            for (int i = 0; i < list.size(); i++) {
                NbtCompound entry = list.getCompound(i);
                int slot = entry.getInt(SLOT_KEY);
                String activity = entry.getString(ACTIVITY_KEY);
                int count = entry.getInt(COUNT_KEY);
                this.slotActivityCounts.computeIfAbsent(slot, k -> new LinkedHashMap<>()).put(activity, count);
            }
        } catch (Exception e) {
            this.lastStatus = "behavior.pattern:load_error=" + e.getMessage();
        }
    }

    private static int timeSlot(long gameTick) {
        long dayTick = Math.max(0L, gameTick) % 24000L;
        return (int) (dayTick / SLOT_TICKS);
    }
}
