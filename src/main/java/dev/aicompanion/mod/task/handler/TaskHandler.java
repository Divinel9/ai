package dev.aicompanion.mod.task.handler;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.CompanionTask;
import java.util.List;
import java.util.Map;

public interface TaskHandler {
    int BASIC_COMMAND_LEVEL = 0;
    int COMBAT_COMMAND_LEVEL = 1;
    int DESTROY_COMMAND_LEVEL = 2;
    int ADMIN_COMMAND_LEVEL = 3;
    int OWNERSHIP_BYPASS_PERMISSION_LEVEL = 3;
    double MAX_DISTANCE_FROM_OWNER = 64.0D;
    double TELEPORT_TRIGGER_DISTANCE = 48.0D;
    int LEASH_CHECK_INTERVAL = 20;

    boolean canHandle(CompanionTask task);

    void execute(CompanionTask task, CompanionEntity companion);

    float estimateTime(CompanionTask task);

    List<String> getRequiredResources(CompanionTask task);

    default boolean canHandle(String type) {
        return false;
    }

    default String handle(String type, Map<String, Object> params) {
        return "task:handler:unsupported";
    }

    default double estimateDuration(Map<String, Object> params) {
        return 0.0D;
    }

    default String getHandlerName() {
        return getClass().getSimpleName();
    }

    default boolean isAvailable() {
        return true;
    }

    default int minimumPermissionLevel(CompanionTask task) {
        String actionId = task == null || task.actionId() == null ? "" : task.actionId().toUpperCase(java.util.Locale.ROOT);
        if (actionId.contains("ADMIN") || actionId.contains("OWNER_TRANSFER")) {
            return ADMIN_COMMAND_LEVEL;
        }
        if (actionId.contains("DESTROY") || actionId.contains("BREAK") || actionId.contains("REMOVE")) {
            return DESTROY_COMMAND_LEVEL;
        }
        if (actionId.contains("COMBAT") || actionId.contains("DEFEND")) {
            return COMBAT_COMMAND_LEVEL;
        }
        return BASIC_COMMAND_LEVEL;
    }

    default boolean requiresOwner(CompanionTask task) {
        String actionId = task == null || task.actionId() == null ? "" : task.actionId().toUpperCase(java.util.Locale.ROOT);
        return actionId.contains("BUILD")
            || actionId.contains("COMBAT")
            || actionId.contains("DEFEND")
            || actionId.contains("DESTROY")
            || actionId.contains("BREAK")
            || actionId.contains("REMOVE");
    }

    default boolean isOwnerWithinRange(double ownerDistance) {
        return ownerDistance >= 0.0D && ownerDistance <= MAX_DISTANCE_FROM_OWNER;
    }

    default boolean shouldTeleportToOwner(double ownerDistance) {
        return ownerDistance >= TELEPORT_TRIGGER_DISTANCE;
    }
}
