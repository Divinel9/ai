package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryEventType;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Map;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Integrate task results into memory.
 * Record what worked, what failed, for future reference.
 */
public final class TaskMemoryIntegrator {

    private static final int MAX_RECORDS = 100;
    private static final String NBT_KEY = "TaskMemoryIntegrator";

    private final Deque<TaskRecord> records = new ArrayDeque<>();
    private final Map<String, TaskStats> statsMap = new LinkedHashMap<>();

    public void recordSuccess(CompanionEntity companion, String taskType, String details, long durationTicks) {
        try {
            addRecord(new TaskRecord(taskType, true, details, durationTicks,
                companion.getWorld().getTime()));

            companion.getMemorySystem().record(
                MemoryEventType.ACTION_OUTCOME,
                "Task succeeded: " + taskType + " - " + details,
                2,
                companion.getWorld().getTime(),
                companion.getBlockPos()
            );

            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "task_memory:success:" + taskType);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[TaskMemoryIntegrator] Swallowed exception", e); // silently handle
        }
    }

    public void recordFailure(CompanionEntity companion, String taskType, String reason, long durationTicks) {
        try {
            addRecord(new TaskRecord(taskType, false, reason, durationTicks,
                companion.getWorld().getTime()));

            companion.getMemorySystem().record(
                MemoryEventType.ACTION_OUTCOME,
                "Task failed: " + taskType + " - " + reason,
                3,
                companion.getWorld().getTime(),
                companion.getBlockPos()
            );

            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "task_memory:failure:" + taskType);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[TaskMemoryIntegrator] Swallowed exception", e); // silently handle
        }
    }

    private void addRecord(TaskRecord record) {
        this.records.addFirst(record);
        if (this.records.size() > MAX_RECORDS) {
            this.records.removeLast();
        }

        TaskStats stats = this.statsMap.computeIfAbsent(record.taskType(), k -> new TaskStats());
        stats.record(record.success(), record.durationTicks());
    }

    public double getSuccessRate(String taskType) {
        TaskStats stats = this.statsMap.get(taskType);
        return stats != null ? stats.getSuccessRate() : 0.0;
    }

    public long getAverageDuration(String taskType) {
        TaskStats stats = this.statsMap.get(taskType);
        return stats != null ? stats.getAverageDuration() : 0L;
    }

    public boolean shouldAvoidTask(String taskType) {
        TaskStats stats = this.statsMap.get(taskType);
        return stats != null && stats.getAttempts() >= 3 && stats.getSuccessRate() < 0.2;
    }

    public String evaluate(CompanionEntity companion) {
        try {
            if (this.records.isEmpty()) {
                return "task_memory:empty";
            }
            int total = this.records.size();
            long successes = this.records.stream().filter(TaskRecord::success).count();
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "task_memory:total=" + total + ":successes=" + successes);
            return "task_memory:ok";
        } catch (Exception e) {
            return "task_memory:error";
        }
    }

    public int getRecordCount() {
        return this.records.size();
    }

    public NbtCompound writeNbt() {
        NbtCompound nbt = new NbtCompound();
        NbtList list = new NbtList();
        for (TaskRecord record : this.records) {
            NbtCompound entry = new NbtCompound();
            entry.putString("Type", record.taskType());
            entry.putBoolean("Success", record.success());
            entry.putString("Details", record.details());
            entry.putLong("Duration", record.durationTicks());
            entry.putLong("Timestamp", record.timestamp());
            list.add(entry);
        }
        nbt.put("Records", list);
        return nbt;
    }

    public void readNbt(NbtCompound nbt) {
        this.records.clear();
        this.statsMap.clear();
        if (nbt.contains("Records")) {
            NbtList list = nbt.getList("Records", NbtElement.COMPOUND_TYPE);
            for (int i = 0; i < list.size(); i++) {
                NbtCompound compound = list.getCompound(i);
                String type = compound.contains("Type") ? compound.getString("Type") : "unknown";
                boolean success = compound.contains("Success") && compound.getBoolean("Success");
                String details = compound.contains("Details") ? compound.getString("Details") : "";
                long duration = compound.contains("Duration") ? compound.getLong("Duration") : 0L;
                long timestamp = compound.contains("Timestamp") ? compound.getLong("Timestamp") : 0L;
                addRecord(new TaskRecord(type, success, details, duration, timestamp));
            }
        }
    }

    record TaskRecord(String taskType, boolean success, String details, long durationTicks, long timestamp) {}

    static final class TaskStats {
        private int attempts;
        private int successes;
        private long totalDuration;

        void record(boolean success, long duration) {
            this.attempts++;
            if (success) this.successes++;
            this.totalDuration += duration;
        }

        double getSuccessRate() {
            return this.attempts > 0 ? (double) this.successes / this.attempts : 0.0;
        }

        long getAverageDuration() {
            return this.attempts > 0 ? this.totalDuration / this.attempts : 0L;
        }

        int getAttempts() {
            return this.attempts;
        }
    }
}
