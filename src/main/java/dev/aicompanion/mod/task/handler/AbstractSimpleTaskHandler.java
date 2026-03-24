package dev.aicompanion.mod.task.handler;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.notification.TaskNotifier;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public abstract class AbstractSimpleTaskHandler implements TaskHandler {
    private static final long TRANSFER_TIMEOUT_TICKS = 1200L;
    private static final boolean BOTH_CONSENT_REQUIRED = true;
    private static final boolean MEMORY_PRESERVE_DEFAULT = true;
    private static final boolean TASK_ERROR_NOTIFY = true;
    private static final boolean RESOURCE_RECOVERY_ENABLED = true;
    private static final boolean FAILED_TASK_LOG = true;
    private static final double MAX_COORDINATE = 30000000.0D;
    private static final double MIN_COORDINATE = -30000000.0D;
    private static final int MAX_QUANTITY = 6400;
    private static final int MIN_QUANTITY = 1;
    private final String actionId;
    private final double estimate;
    private final List<String> requiredResources;
    private final Map<String, OwnershipTransferRequest> transferRequests = new LinkedHashMap<>();
    private final TaskNotifier notifier = new TaskNotifier();

    AbstractSimpleTaskHandler(String actionId, double estimate, List<String> requiredResources) {
        this.actionId = actionId;
        this.estimate = estimate;
        this.requiredResources = List.copyOf(requiredResources);
    }

    @Override
    public boolean canHandle(CompanionTask task) {
        return task != null && task.actionId().toUpperCase(Locale.ROOT).contains(this.actionId);
    }

    @Override
    public void execute(CompanionTask task, CompanionEntity companion) {
        if (task == null) {
            return;
        }
        Map<String, Object> params = extractParams(task);
        long gameTime = companion == null || companion.getWorld() == null ? task.updatedAt() : companion.getWorld().getTime();
        try {
            if (task.actionId().toUpperCase(Locale.ROOT).contains("OWNER_TRANSFER")) {
                String transferResult = processTransfer(task, params);
                task.setResultSummary(transferResult);
                if (transferResult.contains("complete")) {
                    task.markCompleted(gameTime, transferResult);
                } else {
                    task.markBlocked(gameTime, "task:handler:type=" + normalize(task.actionId()) + ":status=" + transferResult);
                }
                return;
            }
            String accessStatus = validateAccess(task, params);
            if (!"accepted".equals(accessStatus)) {
                String rejection = "task:handler:type=" + normalize(task.actionId()) + ":status=" + accessStatus;
                task.setResultSummary(rejection);
                task.markBlocked(gameTime, rejection);
                return;
            }
            String paramStatus = validateParamRanges(params);
            if (!"accepted".equals(paramStatus)) {
                String rejection = "task:handler:type=" + normalize(task.actionId()) + ":status=" + paramStatus;
                task.setResultSummary(rejection);
                task.markBlocked(gameTime, rejection);
                return;
            }
            task.markActive(gameTime);
            String result = handle(task.actionId(), params);
            task.setResultSummary(result);
            if (result.contains("status=missing_") || result.contains("status=blocked") || result.contains("status=unavailable") || result.contains("status=protected")) {
                task.markBlocked(gameTime, result);
                return;
            }
            task.markCompleted(gameTime, result);
        } catch (RuntimeException exception) {
            String failure = failureCode(task, exception);
            task.setResultSummary(failure);
            task.markFailed(gameTime, failure);
            if (TASK_ERROR_NOTIFY) {
                this.notifier.emit(task.actionId(), "failed");
            }
            if (RESOURCE_RECOVERY_ENABLED) {
                this.transferRequests.remove(task.id());
            }
        }
    }

    @Override
    public float estimateTime(CompanionTask task) {
        return (float) this.estimate;
    }

    @Override
    public List<String> getRequiredResources(CompanionTask task) {
        return this.requiredResources;
    }

    @Override
    public boolean canHandle(String type) {
        return type != null && type.toUpperCase(Locale.ROOT).contains(this.actionId);
    }

    @Override
    public String handle(String type, Map<String, Object> params) {
        return "task:handler:type=" + normalize(type) + ":status=accepted";
    }

    @Override
    public double estimateDuration(Map<String, Object> params) {
        return this.estimate;
    }

    protected String requiredParamStatus(Map<String, Object> params, String... requiredKeys) {
        if (requiredKeys == null || requiredKeys.length == 0) {
            return "ok";
        }
        for (String key : requiredKeys) {
            Object value = params == null ? null : params.get(key);
            if (value == null || value.toString().isBlank()) {
                return "missing_" + key;
            }
        }
        return "ok";
    }

    protected String getString(Map<String, Object> params, String key, String fallback) {
        Object value = params == null ? null : params.get(key);
        return value == null || value.toString().isBlank() ? fallback : value.toString();
    }

    protected int getInt(Map<String, Object> params, String key, int fallback) {
        Object value = params == null ? null : params.get(key);
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value instanceof String string) {
            try {
                return Integer.parseInt(string);
            } catch (NumberFormatException ignored) {
                return fallback;
            }
        }
        return fallback;
    }

    protected boolean getBoolean(Map<String, Object> params, String key, boolean fallback) {
        Object value = params == null ? null : params.get(key);
        if (value instanceof Boolean bool) {
            return bool;
        }
        if (value instanceof String string) {
            return Boolean.parseBoolean(string);
        }
        return fallback;
    }

    protected Map<String, Object> extractParams(CompanionTask task) {
        if (task == null) {
            return Map.of();
        }
        JsonObject json = task.params();
        if (json == null || json.isEmpty()) {
            return Map.of();
        }
        Map<String, Object> params = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
            JsonElement value = entry.getValue();
            if (value == null || value.isJsonNull()) {
                continue;
            }
            if (value.isJsonPrimitive()) {
                if (value.getAsJsonPrimitive().isBoolean()) {
                    params.put(entry.getKey(), value.getAsBoolean());
                } else if (value.getAsJsonPrimitive().isNumber()) {
                    params.put(entry.getKey(), value.getAsNumber());
                } else {
                    params.put(entry.getKey(), value.getAsString());
                }
            }
        }
        return Map.copyOf(params);
    }

    private String validateAccess(CompanionTask task, Map<String, Object> params) {
        int requesterPermission = getInt(params, "requester_permission", BASIC_COMMAND_LEVEL);
        boolean requesterIsOwner = getBoolean(params, "requester_is_owner", false);
        if (requiresOwner(task) && !requesterIsOwner && requesterPermission < OWNERSHIP_BYPASS_PERMISSION_LEVEL) {
            return "owner_required";
        }
        if (requesterPermission < minimumPermissionLevel(task)) {
            return "permission_denied";
        }
        return "accepted";
    }

    protected String registerTransferRequest(String taskId, String fromOwner, String toOwner, long currentTick, boolean preserveMemory) {
        if (taskId == null || taskId.isBlank() || fromOwner == null || fromOwner.isBlank() || toOwner == null || toOwner.isBlank()) {
            return "transfer_invalid";
        }
        OwnershipTransferRequest request = new OwnershipTransferRequest(fromOwner, toOwner, currentTick, preserveMemory);
        this.transferRequests.put(taskId, request);
        return "transfer_pending";
    }

    protected String approveTransfer(String taskId, boolean ownerConsent, boolean recipientConsent, long currentTick) {
        OwnershipTransferRequest request = taskId == null ? null : this.transferRequests.get(taskId);
        if (request == null) {
            return "transfer_missing";
        }
        if (currentTick - request.createdTick() > TRANSFER_TIMEOUT_TICKS) {
            this.transferRequests.remove(taskId);
            return "transfer_timeout";
        }
        if (BOTH_CONSENT_REQUIRED && (!ownerConsent || !recipientConsent)) {
            return "transfer_waiting_consent";
        }
        this.transferRequests.remove(taskId);
        return "transfer_complete:memory=" + (request.preserveMemory() ? "preserved" : "reset");
    }

    private String validateTransfer(CompanionTask task, Map<String, Object> params) {
        long currentTick = Math.max(0L, getInt(params, "current_tick", 0));
        String transferAction = getString(params, "transfer_action", "request");
        if ("approve".equalsIgnoreCase(transferAction)) {
            return approveTransfer(
                task.id(),
                getBoolean(params, "owner_consent", false),
                getBoolean(params, "recipient_consent", false),
                currentTick
            );
        }
        return registerTransferRequest(
            task.id(),
            getString(params, "from_owner", ""),
            getString(params, "to_owner", ""),
            currentTick,
            getBoolean(params, "preserve_memory", MEMORY_PRESERVE_DEFAULT)
        );
    }

    private String processTransfer(CompanionTask task, Map<String, Object> params) {
        return validateTransfer(task, params);
    }

    private String validateParamRanges(Map<String, Object> params) {
        if (params == null || params.isEmpty()) {
            return "accepted";
        }
        for (Map.Entry<String, Object> entry : params.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();
            if (isCoordinateKey(key) && !isValidCoordinate(value)) {
                return "invalid_coordinate";
            }
            if (isQuantityKey(key) && !isValidQuantity(value)) {
                return "invalid_quantity";
            }
            if (isDistanceKey(key) && !isValidDistance(value)) {
                return "invalid_distance";
            }
        }
        return "accepted";
    }

    private static String normalize(String type) {
        return type == null ? "unknown" : type.toLowerCase(Locale.ROOT);
    }

    private boolean isCoordinateKey(String key) {
        String normalized = key == null ? "" : key.toLowerCase(Locale.ROOT);
        return normalized.equals("x")
            || normalized.equals("y")
            || normalized.equals("z")
            || normalized.endsWith("_x")
            || normalized.endsWith("_y")
            || normalized.endsWith("_z");
    }

    private boolean isQuantityKey(String key) {
        String normalized = key == null ? "" : key.toLowerCase(Locale.ROOT);
        return normalized.equals("size")
            || normalized.contains("count")
            || normalized.contains("quantity")
            || normalized.contains("amount")
            || normalized.contains("stack");
    }

    private boolean isDistanceKey(String key) {
        String normalized = key == null ? "" : key.toLowerCase(Locale.ROOT);
        return normalized.contains("distance")
            || normalized.contains("radius")
            || normalized.contains("range");
    }

    private boolean isValidCoordinate(Object value) {
        Double numeric = asDouble(value);
        return numeric != null && numeric >= MIN_COORDINATE && numeric <= MAX_COORDINATE;
    }

    private boolean isValidQuantity(Object value) {
        Double numeric = asDouble(value);
        return numeric != null && numeric >= MIN_QUANTITY && numeric <= MAX_QUANTITY;
    }

    private boolean isValidDistance(Object value) {
        Double numeric = asDouble(value);
        return numeric != null && numeric >= 0.0D && numeric <= MAX_COORDINATE;
    }

    private Double asDouble(Object value) {
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        if (value instanceof String string) {
            try {
                return Double.parseDouble(string);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private String failureCode(CompanionTask task, RuntimeException exception) {
        String base = "task:handler:type=" + normalize(task == null ? null : task.actionId()) + ":status=failed";
        if (!FAILED_TASK_LOG || exception == null) {
            return base;
        }
        String reason = exception.getClass().getSimpleName().toLowerCase(Locale.ROOT);
        return base + ":reason=" + reason;
    }

    private record OwnershipTransferRequest(String fromOwner, String toOwner, long createdTick, boolean preserveMemory) {
        private OwnershipTransferRequest {
            fromOwner = fromOwner == null ? "" : fromOwner;
            toOwner = toOwner == null ? "" : toOwner;
            createdTick = Math.max(0L, createdTick);
        }
    }
}
