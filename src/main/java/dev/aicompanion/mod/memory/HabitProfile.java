package dev.aicompanion.mod.memory;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import net.minecraft.nbt.NbtCompound;

public final class HabitProfile {
    public static final int HABIT_SLOTS = 4;
    public static final int HABIT_MORNING = 0;
    public static final int HABIT_AFTERNOON = 1;
    public static final int HABIT_EVENING = 2;
    public static final int HABIT_NIGHT = 3;
    public static final float PREDICTION_MIN_CONFIDENCE = 0.5F;
    private static final String EXPLORATION_STYLE_KEY = "ExplorationStyle";
    private static final String AUTONOMY_PREFERENCE_KEY = "AutonomyPreference";
    private static final String COMBAT_CONFIDENCE_KEY = "CombatConfidence";
    private static final String HOME_STYLE_KEY = "HomeStyle";
    private static final String SPRINT_RATIO_KEY = "SprintRatio";
    private static final String SNEAK_RATIO_KEY = "SneakRatio";
    private static final String COMBAT_RATIO_KEY = "CombatRatio";
    private static final String BASE_AFFINITY_KEY = "BaseAffinity";
    private static final String COMMAND_COUNT_KEY = "CommandCount";
    private static final String HABITS_KEY = "Habits";
    private static final long FULL_DAY_TICKS = 24000L;
    private static final long SLOT_TICKS = FULL_DAY_TICKS / HABIT_SLOTS;

    private final String explorationStyle;
    private final String autonomyPreference;
    private final String combatConfidence;
    private final String homeStyle;
    private final float sprintRatio;
    private final float sneakRatio;
    private final float combatRatio;
    private final float baseAffinity;
    private final int commandCount;
    private final Map<String, int[]> habitCounts = new LinkedHashMap<>();
    private final Map<String, Double> habitValues = new LinkedHashMap<>();

    public HabitProfile(
        String explorationStyle,
        String autonomyPreference,
        String combatConfidence,
        String homeStyle,
        float sprintRatio,
        float sneakRatio,
        float combatRatio,
        float baseAffinity,
        int commandCount
    ) {
        this.explorationStyle = blankDefault(explorationStyle);
        this.autonomyPreference = blankDefault(autonomyPreference);
        this.combatConfidence = blankDefault(combatConfidence);
        this.homeStyle = blankDefault(homeStyle);
        this.sprintRatio = sprintRatio;
        this.sneakRatio = sneakRatio;
        this.combatRatio = combatRatio;
        this.baseAffinity = baseAffinity;
        this.commandCount = commandCount;
    }

    public static HabitProfile empty() {
        return new HabitProfile("", "", "", "", 0.0F, 0.0F, 0.0F, 0.0F, 0);
    }

    public String explorationStyle() {
        return this.explorationStyle;
    }

    public String autonomyPreference() {
        return this.autonomyPreference;
    }

    public String combatConfidence() {
        return this.combatConfidence;
    }

    public String homeStyle() {
        return this.homeStyle;
    }

    public float sprintRatio() {
        return this.sprintRatio;
    }

    public float sneakRatio() {
        return this.sneakRatio;
    }

    public float combatRatio() {
        return this.combatRatio;
    }

    public float baseAffinity() {
        return this.baseAffinity;
    }

    public int commandCount() {
        return this.commandCount;
    }

    public Map<String, int[]> habitCounts() {
        Map<String, int[]> snapshot = new LinkedHashMap<>();
        this.habitCounts.forEach((key, counts) -> snapshot.put(key, counts.clone()));
        return Map.copyOf(snapshot);
    }

    public void updateHabit(String habitKey, double value) {
        String normalized = normalizeActivity(habitKey);
        if (normalized.isBlank()) {
            return;
        }
        double previous = this.habitValues.getOrDefault(normalized, 0.0D);
        double updated = previous * 0.9D + value * 0.1D;
        this.habitValues.put(normalized, updated);
        while (this.habitValues.size() > 32) {
            String weakest = this.habitValues.entrySet().stream()
                .min(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(null);
            if (weakest == null) {
                return;
            }
            this.habitValues.remove(weakest);
        }
    }

    public void recordHabit(String activity, long worldTimeTicks) {
        String normalized = normalizeActivity(activity);
        if (normalized.isBlank()) {
            return;
        }
        int slot = slotFor(worldTimeTicks);
        this.habitCounts.computeIfAbsent(normalized, ignored -> new int[HABIT_SLOTS])[slot]++;
    }

    public void recordActivity(String activity, long tick) {
        recordHabit(activity, tick);
    }

    public String predictActivity(long worldTimeTicks) {
        int slot = slotFor(worldTimeTicks);
        java.util.Optional<Map.Entry<String, int[]>> best = this.habitCounts.entrySet().stream()
            .filter(entry -> total(entry.getValue()) > 0)
            .max(java.util.Comparator
                .comparingDouble((Map.Entry<String, int[]> entry) -> confidence(entry.getValue(), slot))
                .thenComparing(Map.Entry::getKey));
        if (best.isEmpty() || confidence(best.get().getValue(), slot) < PREDICTION_MIN_CONFIDENCE) {
            return "";
        }
        return best.get().getKey();
    }

    public int getMostActiveHour() {
        int[] hourly = new int[24];
        this.habitCounts.values().forEach(counts -> {
            for (int slot = 0; slot < HABIT_SLOTS; slot++) {
                int hourStart = slot * 6;
                hourly[hourStart] += counts[slot];
            }
        });
        int bestHour = 0;
        int bestCount = -1;
        for (int hour = 0; hour < hourly.length; hour++) {
            if (hourly[hour] > bestCount) {
                bestCount = hourly[hour];
                bestHour = hour;
            }
        }
        return bestHour;
    }

    public java.util.List<String> getPreferredActivities() {
        return this.habitCounts.entrySet().stream()
            .sorted((left, right) -> Integer.compare(total(right.getValue()), total(left.getValue())))
            .map(Map.Entry::getKey)
            .toList();
    }

    public double getHabitStrength(String activity) {
        String normalized = normalizeActivity(activity);
        int[] counts = this.habitCounts.get(normalized);
        if (counts == null) {
            return 0.0D;
        }
        int grandTotal = this.habitCounts.values().stream().mapToInt(HabitProfile::total).sum();
        return grandTotal <= 0 ? 0.0D : Math.max(0.0D, Math.min(1.0D, total(counts) / (double) grandTotal));
    }

    public NbtCompound toNbt() {
        NbtCompound nbt = new NbtCompound();
        nbt.putString(EXPLORATION_STYLE_KEY, this.explorationStyle);
        nbt.putString(AUTONOMY_PREFERENCE_KEY, this.autonomyPreference);
        nbt.putString(COMBAT_CONFIDENCE_KEY, this.combatConfidence);
        nbt.putString(HOME_STYLE_KEY, this.homeStyle);
        nbt.putFloat(SPRINT_RATIO_KEY, this.sprintRatio);
        nbt.putFloat(SNEAK_RATIO_KEY, this.sneakRatio);
        nbt.putFloat(COMBAT_RATIO_KEY, this.combatRatio);
        nbt.putFloat(BASE_AFFINITY_KEY, this.baseAffinity);
        nbt.putInt(COMMAND_COUNT_KEY, this.commandCount);
        NbtCompound habits = new NbtCompound();
        this.habitCounts.forEach((activity, counts) -> {
            NbtCompound entry = new NbtCompound();
            for (int slot = 0; slot < HABIT_SLOTS; slot++) {
                entry.putInt("Slot" + slot, counts[slot]);
            }
            habits.put(activity, entry);
        });
        nbt.put(HABITS_KEY, habits);
        return nbt;
    }

    public static HabitProfile fromNbt(NbtCompound nbt) {
        HabitProfile profile = new HabitProfile(
            nbt.getString(EXPLORATION_STYLE_KEY),
            nbt.getString(AUTONOMY_PREFERENCE_KEY),
            nbt.getString(COMBAT_CONFIDENCE_KEY),
            nbt.getString(HOME_STYLE_KEY),
            nbt.getFloat(SPRINT_RATIO_KEY),
            nbt.getFloat(SNEAK_RATIO_KEY),
            nbt.getFloat(COMBAT_RATIO_KEY),
            nbt.getFloat(BASE_AFFINITY_KEY),
            nbt.getInt(COMMAND_COUNT_KEY)
        );
        NbtCompound habits = nbt.getCompound(HABITS_KEY);
        for (String activity : habits.getKeys()) {
            NbtCompound entry = habits.getCompound(activity);
            int[] counts = new int[HABIT_SLOTS];
            for (int slot = 0; slot < HABIT_SLOTS; slot++) {
                counts[slot] = Math.max(0, entry.getInt("Slot" + slot));
            }
            profile.habitCounts.put(activity, counts);
        }
        return profile;
    }

    private static String normalizeActivity(String activity) {
        return activity == null ? "" : activity.trim().toLowerCase(java.util.Locale.ROOT);
    }

    private static String blankDefault(String value) {
        return value == null ? "" : value;
    }

    private static int slotFor(long worldTimeTicks) {
        long normalized = Math.floorMod(worldTimeTicks, FULL_DAY_TICKS);
        return (int) Math.min(HABIT_SLOTS - 1, normalized / SLOT_TICKS);
    }

    private static int total(int[] counts) {
        int sum = 0;
        for (int slot = 0; slot < HABIT_SLOTS; slot++) {
            sum += Math.max(0, counts[slot]);
        }
        return sum;
    }

    private static float confidence(int[] counts, int slot) {
        int total = total(counts);
        if (total <= 0 || slot < 0 || slot >= HABIT_SLOTS) {
            return 0.0F;
        }
        return (float) Math.max(0, counts[slot]) / total;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof HabitProfile profile)) {
            return false;
        }
        return Float.compare(this.sprintRatio, profile.sprintRatio) == 0
            && Float.compare(this.sneakRatio, profile.sneakRatio) == 0
            && Float.compare(this.combatRatio, profile.combatRatio) == 0
            && Float.compare(this.baseAffinity, profile.baseAffinity) == 0
            && this.commandCount == profile.commandCount
            && Objects.equals(this.explorationStyle, profile.explorationStyle)
            && Objects.equals(this.autonomyPreference, profile.autonomyPreference)
            && Objects.equals(this.combatConfidence, profile.combatConfidence)
            && Objects.equals(this.homeStyle, profile.homeStyle)
            && equalHabitCounts(profile.habitCounts);
    }

    @Override
    public int hashCode() {
        int hash = Objects.hash(
            this.explorationStyle,
            this.autonomyPreference,
            this.combatConfidence,
            this.homeStyle,
            this.sprintRatio,
            this.sneakRatio,
            this.combatRatio,
            this.baseAffinity,
            this.commandCount
        );
        for (Map.Entry<String, int[]> entry : this.habitCounts.entrySet()) {
            hash = 31 * hash + Objects.hash(entry.getKey(), java.util.Arrays.hashCode(entry.getValue()));
        }
        return hash;
    }

    private boolean equalHabitCounts(Map<String, int[]> other) {
        if (this.habitCounts.size() != other.size()) {
            return false;
        }
        for (Map.Entry<String, int[]> entry : this.habitCounts.entrySet()) {
            int[] candidate = other.get(entry.getKey());
            if (candidate == null || !java.util.Arrays.equals(entry.getValue(), candidate)) {
                return false;
            }
        }
        return true;
    }
}
