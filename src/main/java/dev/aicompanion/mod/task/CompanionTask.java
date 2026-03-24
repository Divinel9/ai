package dev.aicompanion.mod.task;

import com.google.gson.JsonObject;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.nbt.NbtCompound;

public final class CompanionTask {
    static final long DAY_END_TICK = 13000L;
    private static final String ID_KEY = "Id";
    private static final String ACTION_ID_KEY = "ActionId";
    private static final String GOAL_KEY = "Goal";
    private static final String SOURCE_KEY = "Source";
    private static final String PARAMS_KEY = "Params";
    private static final String STATUS_KEY = "Status";
    private static final String CREATED_AT_KEY = "CreatedAt";
    private static final String UPDATED_AT_KEY = "UpdatedAt";
    private static final String REASON_KEY = "Reason";
    private static final String RESULT_KEY = "Result";
    private static final String RESULT_SUMMARY_KEY = "ResultSummary";
    static final String PRIORITY_KEY = "Priority";
    static final String MAX_DURATION_KEY = "MaxDuration";
    static final String RETRY_COUNT_KEY = "RetryCount";
    static final String MAX_RETRIES_KEY = "MaxRetries";
    static final String TIME_CONDITION_KEY = "TimeCondition";

    private final String id;
    private final String actionId;
    private final String goal;
    private final String source;
    private final JsonObject params;
    private TaskStatus status;
    private final long createdAt;
    private long updatedAt;
    private String reason;
    private String result;
    private String resultSummary;
    private TaskPriority priority;
    private long maxDurationTicks;
    private int retryCount;
    private int maxRetries;
    private String timeCondition;

    public CompanionTask(String actionId, String goal, String source, JsonObject params, long createdAt, String reason) {
        this(
            UUID.randomUUID().toString(),
            actionId,
            goal,
            source,
            params,
            TaskStatus.PENDING,
            createdAt,
            createdAt,
            reason,
            "",
            "",
            TaskPriority.NORMAL,
            -1L,
            0,
            0,
            "any"
        );
    }

    public CompanionTask(
        String id,
        String actionId,
        String goal,
        String source,
        JsonObject params,
        TaskStatus status,
        long createdAt,
        long updatedAt,
        String reason,
        String result,
        String resultSummary
    ) {
        this(
            id,
            actionId,
            goal,
            source,
            params,
            status,
            createdAt,
            updatedAt,
            reason,
            result,
            resultSummary,
            TaskPriority.NORMAL,
            -1L,
            0,
            0,
            "any"
        );
    }

    public CompanionTask(
        String id,
        String actionId,
        String goal,
        String source,
        JsonObject params,
        TaskStatus status,
        long createdAt,
        long updatedAt,
        String reason,
        String result,
        String resultSummary,
        TaskPriority priority,
        long maxDurationTicks,
        int retryCount,
        int maxRetries,
        String timeCondition
    ) {
        this.id = id == null || id.isBlank() ? UUID.randomUUID().toString() : id;
        this.actionId = actionId == null || actionId.isBlank() ? "CHAT" : actionId;
        this.goal = goal == null ? "" : goal;
        this.source = source == null ? "" : source;
        this.params = params == null ? new JsonObject() : params.deepCopy();
        this.status = status == null ? TaskStatus.PENDING : status;
        this.createdAt = Math.max(0L, createdAt);
        this.updatedAt = Math.max(this.createdAt, updatedAt);
        this.reason = reason == null ? "" : reason;
        this.result = result == null ? "" : result;
        this.resultSummary = resultSummary == null ? "" : resultSummary;
        this.priority = priority == null ? TaskPriority.NORMAL : priority;
        this.maxDurationTicks = maxDurationTicks <= 0L ? -1L : maxDurationTicks;
        this.retryCount = Math.max(0, retryCount);
        this.maxRetries = Math.max(0, maxRetries);
        this.timeCondition = normalizeTimeCondition(timeCondition);
    }

    public String id() {
        return this.id;
    }

    public String actionId() {
        return this.actionId;
    }

    public String goal() {
        return this.goal;
    }

    public String source() {
        return this.source;
    }

    public JsonObject params() {
        return this.params.deepCopy();
    }

    public void setBlockedReason(String blockedReason) {
        if (blockedReason == null || blockedReason.isBlank()) {
            return;
        }
        this.params.addProperty("blocked_reason", blockedReason);
    }

    public TaskStatus status() {
        return this.status;
    }

    public long createdAt() {
        return this.createdAt;
    }

    public long updatedAt() {
        return this.updatedAt;
    }

    public String reason() {
        return this.reason;
    }

    public String result() {
        return this.result;
    }

    public String resultSummary() {
        return this.resultSummary == null ? "" : this.resultSummary;
    }

    public TaskPriority priority() {
        return this.priority == null ? TaskPriority.NORMAL : this.priority;
    }

    public long maxDurationTicks() {
        return this.maxDurationTicks;
    }

    public int retryCount() {
        return this.retryCount;
    }

    public int maxRetries() {
        return this.maxRetries;
    }

    public String timeCondition() {
        return this.timeCondition == null ? "any" : this.timeCondition;
    }

    public void setResultSummary(String resultSummary) {
        this.resultSummary = resultSummary == null ? "" : resultSummary;
    }

    public void setPriority(TaskPriority priority) {
        this.priority = priority == null ? TaskPriority.NORMAL : priority;
    }

    public void setMaxDurationTicks(long maxDurationTicks) {
        this.maxDurationTicks = maxDurationTicks <= 0L ? -1L : maxDurationTicks;
    }

    public void incrementRetry() {
        this.retryCount++;
    }

    public boolean canRetry() {
        return this.retryCount < this.maxRetries;
    }

    public void setMaxRetries(int maxRetries) {
        this.maxRetries = Math.max(0, maxRetries);
    }

    public void setTimeCondition(String condition) {
        this.timeCondition = normalizeTimeCondition(condition);
    }

    public boolean isExecutableAt(long timeOfDay) {
        long normalized = Math.floorMod(timeOfDay, 24000L);
        return switch (timeCondition()) {
            case "day" -> normalized < DAY_END_TICK;
            case "night" -> normalized >= DAY_END_TICK;
            default -> true;
        };
    }

    public boolean isTerminal() {
        return this.status == TaskStatus.COMPLETED || this.status == TaskStatus.FAILED || this.status == TaskStatus.CANCELLED;
    }

    public int executionTicks() {
        return (int) Math.max(0L, this.updatedAt - this.createdAt);
    }

    public TaskResultSummary.TaskResult toTaskResult() {
        return new TaskResultSummary.TaskResult(this.id, this.status.name().toLowerCase(Locale.ROOT), executionTicks(), resultSummary());
    }

    public void markActive(long gameTime) {
        this.status = TaskStatus.ACTIVE;
        this.updatedAt = Math.max(this.updatedAt, gameTime);
    }

    public void markPending(long gameTime) {
        this.status = TaskStatus.PENDING;
        this.updatedAt = Math.max(this.updatedAt, gameTime);
    }

    public void markCompleted(long gameTime, String reason) {
        this.status = TaskStatus.COMPLETED;
        this.updatedAt = Math.max(this.updatedAt, gameTime);
        this.reason = reason == null ? "" : reason;
        this.result = this.reason;
        preserveOrDefaultResultSummary();
    }

    public void markBlocked(long gameTime, String reason) {
        this.status = TaskStatus.BLOCKED;
        this.updatedAt = Math.max(this.updatedAt, gameTime);
        this.reason = reason == null ? "" : reason;
        setBlockedReason(this.reason);
    }

    public void markFailed(long gameTime, String reason) {
        this.status = TaskStatus.FAILED;
        this.updatedAt = Math.max(this.updatedAt, gameTime);
        this.reason = reason == null ? "" : reason;
        this.result = this.reason;
        preserveOrDefaultResultSummary();
    }

    public void markCancelled(long gameTime, String reason) {
        this.status = TaskStatus.CANCELLED;
        this.updatedAt = Math.max(this.updatedAt, gameTime);
        this.reason = reason == null ? "" : reason;
        this.result = this.reason;
        preserveOrDefaultResultSummary();
    }

    public void resetForRetry(long gameTime) {
        this.status = TaskStatus.PENDING;
        this.updatedAt = Math.max(this.updatedAt, gameTime);
        this.reason = "";
        this.result = "";
    }

    private void preserveOrDefaultResultSummary() {
        if (this.resultSummary == null || this.resultSummary.isBlank()) {
            this.resultSummary = this.result;
        }
    }

    public NbtCompound toNbt() {
        NbtCompound nbt = new NbtCompound();
        nbt.putString(ID_KEY, this.id);
        nbt.putString(ACTION_ID_KEY, this.actionId);
        nbt.putString(GOAL_KEY, this.goal);
        nbt.putString(SOURCE_KEY, this.source);
        nbt.putString(PARAMS_KEY, this.params.toString());
        nbt.putString(STATUS_KEY, this.status.name());
        nbt.putLong(CREATED_AT_KEY, this.createdAt);
        nbt.putLong(UPDATED_AT_KEY, this.updatedAt);
        nbt.putString(REASON_KEY, this.reason);
        nbt.putString(RESULT_KEY, this.result);
        nbt.putString(RESULT_SUMMARY_KEY, resultSummary());
        nbt.putString(PRIORITY_KEY, priority().name());
        nbt.putLong(MAX_DURATION_KEY, maxDurationTicks());
        nbt.putInt(RETRY_COUNT_KEY, retryCount());
        nbt.putInt(MAX_RETRIES_KEY, maxRetries());
        nbt.putString(TIME_CONDITION_KEY, timeCondition());
        return nbt;
    }

    public static CompanionTask fromNbt(NbtCompound nbt) {
        JsonObject params;
        try {
            params = com.google.gson.JsonParser.parseString(nbt.getString(PARAMS_KEY)).getAsJsonObject();
        } catch (RuntimeException exception) {
            params = new JsonObject();
        }
        return new CompanionTask(
            nbt.getString(ID_KEY),
            nbt.getString(ACTION_ID_KEY),
            nbt.getString(GOAL_KEY),
            nbt.getString(SOURCE_KEY),
            params,
            TaskStatus.parse(nbt.getString(STATUS_KEY)),
            nbt.getLong(CREATED_AT_KEY),
            nbt.getLong(UPDATED_AT_KEY),
            nbt.getString(REASON_KEY),
            nbt.getString(RESULT_KEY),
            nbt.getString(RESULT_SUMMARY_KEY),
            parsePriority(nbt.getString(PRIORITY_KEY)),
            nbt.contains(MAX_DURATION_KEY) ? nbt.getLong(MAX_DURATION_KEY) : -1L,
            nbt.contains(RETRY_COUNT_KEY) ? nbt.getInt(RETRY_COUNT_KEY) : 0,
            nbt.contains(MAX_RETRIES_KEY) ? nbt.getInt(MAX_RETRIES_KEY) : 0,
            nbt.getString(TIME_CONDITION_KEY)
        );
    }

    private static TaskPriority parsePriority(String value) {
        if (value == null || value.isBlank()) {
            return TaskPriority.NORMAL;
        }
        try {
            return TaskPriority.valueOf(value);
        } catch (IllegalArgumentException exception) {
            return TaskPriority.NORMAL;
        }
    }

    private static String normalizeTimeCondition(String condition) {
        String normalized = condition == null ? "" : condition.trim().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "day", "night" -> normalized;
            default -> "any";
        };
    }
}
