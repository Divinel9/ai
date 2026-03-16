package dev.aicompanion.mod.task;

import com.google.gson.JsonObject;
import java.util.UUID;
import net.minecraft.nbt.NbtCompound;

public final class CompanionTask {
    private static final String ID_KEY = "Id";
    private static final String ACTION_ID_KEY = "ActionId";
    private static final String GOAL_KEY = "Goal";
    private static final String SOURCE_KEY = "Source";
    private static final String PARAMS_KEY = "Params";
    private static final String STATUS_KEY = "Status";
    private static final String CREATED_AT_KEY = "CreatedAt";
    private static final String UPDATED_AT_KEY = "UpdatedAt";
    private static final String REASON_KEY = "Reason";

    private final String id;
    private final String actionId;
    private final String goal;
    private final String source;
    private final JsonObject params;
    private TaskStatus status;
    private final long createdAt;
    private long updatedAt;
    private String reason;

    public CompanionTask(String actionId, String goal, String source, JsonObject params, long createdAt, String reason) {
        this(UUID.randomUUID().toString(), actionId, goal, source, params, TaskStatus.PENDING, createdAt, createdAt, reason);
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
        String reason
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

    public boolean isTerminal() {
        return this.status == TaskStatus.COMPLETED || this.status == TaskStatus.FAILED || this.status == TaskStatus.CANCELLED;
    }

    public void markActive(long gameTime) {
        this.status = TaskStatus.ACTIVE;
        this.updatedAt = Math.max(this.updatedAt, gameTime);
    }

    public void markCompleted(long gameTime, String reason) {
        this.status = TaskStatus.COMPLETED;
        this.updatedAt = Math.max(this.updatedAt, gameTime);
        this.reason = reason == null ? "" : reason;
    }

    public void markFailed(long gameTime, String reason) {
        this.status = TaskStatus.FAILED;
        this.updatedAt = Math.max(this.updatedAt, gameTime);
        this.reason = reason == null ? "" : reason;
    }

    public void markCancelled(long gameTime, String reason) {
        this.status = TaskStatus.CANCELLED;
        this.updatedAt = Math.max(this.updatedAt, gameTime);
        this.reason = reason == null ? "" : reason;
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
            TaskStatus.valueOf(nbt.getString(STATUS_KEY)),
            nbt.getLong(CREATED_AT_KEY),
            nbt.getLong(UPDATED_AT_KEY),
            nbt.getString(REASON_KEY)
        );
    }
}
