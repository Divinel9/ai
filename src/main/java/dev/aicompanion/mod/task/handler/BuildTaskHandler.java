package dev.aicompanion.mod.task.handler;

import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class BuildTaskHandler extends AbstractSimpleTaskHandler {
    private static final double PROTECTION_RADIUS = 32.0D;
    private static final int GRIEF_DETECTION_THRESHOLD = 10;
    private static final long GRIEF_BLOCK_DURATION_TICKS = 6000L;

    public BuildTaskHandler() {
        super("BUILD", 400.0D, List.of("blocks"));
    }

    @Override
    public boolean canHandle(String taskType) {
        String normalized = taskType == null ? "" : taskType.toLowerCase(Locale.ROOT);
        return normalized.contains("build") || normalized.contains("structure");
    }

    @Override
    public String handle(String taskType, Map<String, Object> params) {
        String status = requiredParamStatus(params, "size", "location");
        if (isProtectedEdit(params)) {
            status = "protected_area";
        }
        boolean hasBlocks = getBoolean(params, "blocks", true);
        if (!hasBlocks) {
            status = "missing_blocks";
        }
        return "task:build:status=" + status
            + ":style=" + getString(params, "style", "basic")
            + ":size=" + getInt(params, "size", 1);
    }

    @Override
    public double estimateDuration(Map<String, Object> params) {
        return 200.0D + (Math.max(1, getInt(params, "size", 1)) * 60.0D);
    }

    private boolean isProtectedEdit(Map<String, Object> params) {
        String mode = getString(params, "modify_mode", "build").toLowerCase(Locale.ROOT);
        boolean destructive = mode.contains("destroy") || mode.contains("break") || mode.contains("remove");
        if (!destructive) {
            return false;
        }
        boolean requesterIsOwner = getBoolean(params, "requester_is_owner", false);
        boolean structureOwnedByRequester = getBoolean(params, "structure_owned_by_requester", false);
        double distanceFromCore = Math.max(0.0D, getInt(params, "distance_from_protected_core", 0));
        int pendingBreakCount = Math.max(0, getInt(params, "pending_break_count", 0));
        long recentGriefTicks = Math.max(0L, getInt(params, "recent_grief_ticks", 0));
        boolean protectedArea = distanceFromCore <= PROTECTION_RADIUS
            && (pendingBreakCount >= GRIEF_DETECTION_THRESHOLD
                || (recentGriefTicks > 0L && recentGriefTicks <= GRIEF_BLOCK_DURATION_TICKS));
        return protectedArea && !(requesterIsOwner && structureOwnedByRequester);
    }
}
