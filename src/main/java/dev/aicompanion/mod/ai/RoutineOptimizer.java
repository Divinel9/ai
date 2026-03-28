package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Optimize daily routines based on past performance.
 * Which order is most efficient? Learn from experience.
 */
public final class RoutineOptimizer {

    private static final int MAX_HISTORY = 50;
    private static final double LEARNING_RATE = 0.1;
    private static final String NBT_KEY = "RoutineOptimizer";

    private final Map<String, ActivityRecord> activityRecords = new LinkedHashMap<>();
    private final List<String> currentRoutineOrder = new ArrayList<>();
    private long lastOptimizationTick;

    public void tick(CompanionEntity companion) {
        try {
            long gameTime = companion.getWorld().getTime();
            if (gameTime - this.lastOptimizationTick < 24000L) {
                return;
            }
            this.lastOptimizationTick = gameTime;

            optimizeOrder();
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "routine:optimized:activities=" + this.currentRoutineOrder.size());
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[RoutineOptimizer] Swallowed exception", e); // silently handle
        }
    }

    public void recordOutcome(String activity, long durationTicks, boolean success) {
        try {
            ActivityRecord record = this.activityRecords.computeIfAbsent(
                activity, k -> new ActivityRecord(k));
            record.addOutcome(durationTicks, success);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[RoutineOptimizer] Swallowed exception", e); // silently handle
        }
    }

    public List<String> getOptimizedOrder() {
        return List.copyOf(this.currentRoutineOrder);
    }

    private void optimizeOrder() {
        List<Map.Entry<String, ActivityRecord>> entries = new ArrayList<>(this.activityRecords.entrySet());
        entries.sort(Comparator.comparingDouble(e ->
            -e.getValue().getEfficiencyScore()));

        this.currentRoutineOrder.clear();
        for (Map.Entry<String, ActivityRecord> entry : entries) {
            this.currentRoutineOrder.add(entry.getKey());
        }
    }

    public String evaluate(CompanionEntity companion) {
        try {
            if (this.activityRecords.isEmpty()) {
                return "routine:no_data";
            }
            optimizeOrder();
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "routine:evaluated:" + this.currentRoutineOrder.size());
            return "routine:ok";
        } catch (Exception e) {
            return "routine:error";
        }
    }

    public double getEfficiency(String activity) {
        ActivityRecord record = this.activityRecords.get(activity);
        return record != null ? record.getEfficiencyScore() : 0.0;
    }

    public NbtCompound writeNbt() {
        NbtCompound nbt = new NbtCompound();
        NbtList list = new NbtList();
        for (ActivityRecord record : this.activityRecords.values()) {
            list.add(record.writeNbt());
        }
        nbt.put("Records", list);
        nbt.putLong("LastOptTick", this.lastOptimizationTick);
        return nbt;
    }

    public void readNbt(NbtCompound nbt) {
        this.activityRecords.clear();
        this.lastOptimizationTick = nbt.contains("LastOptTick") ? nbt.getLong("LastOptTick") : 0L;
        if (nbt.contains("Records")) {
            NbtList list = nbt.getList("Records", 10);
            for (int i = 0; i < list.size(); i++) {
                NbtCompound compound = list.getCompound(i);
                ActivityRecord record = ActivityRecord.fromNbt(compound);
                this.activityRecords.put(record.getName(), record);
            }
        }
    }

    static final class ActivityRecord {
        private final String name;
        private int totalAttempts;
        private int successes;
        private long totalDuration;

        ActivityRecord(String name) {
            this.name = name;
        }

        void addOutcome(long duration, boolean success) {
            this.totalAttempts++;
            this.totalDuration += duration;
            if (success) this.successes++;
            if (this.totalAttempts > MAX_HISTORY) {
                this.totalAttempts = MAX_HISTORY;
                this.successes = Math.min(this.successes, MAX_HISTORY);
            }
        }

        double getEfficiencyScore() {
            if (this.totalAttempts == 0) return 0.0;
            double successRate = (double) this.successes / this.totalAttempts;
            double avgDuration = (double) this.totalDuration / this.totalAttempts;
            double timeEfficiency = 1.0 / (1.0 + avgDuration / 1200.0);
            return successRate * 0.7 + timeEfficiency * 0.3;
        }

        String getName() {
            return this.name;
        }

        NbtCompound writeNbt() {
            NbtCompound nbt = new NbtCompound();
            nbt.putString("Name", this.name);
            nbt.putInt("Attempts", this.totalAttempts);
            nbt.putInt("Successes", this.successes);
            nbt.putLong("Duration", this.totalDuration);
            return nbt;
        }

        static ActivityRecord fromNbt(NbtCompound nbt) {
            String name = nbt.contains("Name") ? nbt.getString("Name") : "unknown";
            ActivityRecord record = new ActivityRecord(name);
            record.totalAttempts = nbt.contains("Attempts") ? nbt.getInt("Attempts") : 0;
            record.successes = nbt.contains("Successes") ? nbt.getInt("Successes") : 0;
            record.totalDuration = nbt.contains("Duration") ? nbt.getLong("Duration") : 0L;
            return record;
        }
    }
}
