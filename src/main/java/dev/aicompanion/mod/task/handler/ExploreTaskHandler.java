package dev.aicompanion.mod.task.handler;

import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ExploreTaskHandler extends AbstractSimpleTaskHandler {
    private static final double PORTAL_DETECT_RANGE = 8.0D;
    private static final long DIMENSION_TRANSITION_TIMEOUT = 200L;
    private static final boolean STATE_PRESERVE_ON_TRANSITION = true;

    public ExploreTaskHandler() {
        super("EXPLORE", 300.0D, List.of("food"));
    }

    @Override
    public boolean canHandle(String taskType) {
        return taskType != null && taskType.toLowerCase(Locale.ROOT).contains("explore");
    }

    @Override
    public String handle(String taskType, Map<String, Object> params) {
        int distance = estimateDistance(params);
        String status = requiredParamStatus(params, "direction");
        if (isDimensionTransition(params)) {
            status = transitionStatus(params);
        } else if (getBoolean(params, "danger", false)) {
            status = "retreat";
        }
        return "task:explore:status=" + status + ":distance=" + distance + ":state_preserve=" + STATE_PRESERVE_ON_TRANSITION;
    }

    public int estimateDistance(Map<String, Object> params) {
        return Math.max(16, getInt(params, "distance", 64));
    }

    private boolean isDimensionTransition(Map<String, Object> params) {
        String ownerDimension = getString(params, "owner_dimension", "");
        String companionDimension = getString(params, "companion_dimension", "");
        return !ownerDimension.isBlank() && !companionDimension.isBlank() && !ownerDimension.equals(companionDimension);
    }

    private String transitionStatus(Map<String, Object> params) {
        double portalDistance = Math.max(0.0D, getInt(params, "portal_distance", (int) Math.round(PORTAL_DETECT_RANGE * 2.0D)));
        boolean portalFound = getBoolean(params, "portal_found", false);
        long waitingTicks = Math.max(0L, getInt(params, "transition_wait_ticks", 0));
        if (!portalFound || portalDistance > PORTAL_DETECT_RANGE) {
            return "search_portal";
        }
        if (waitingTicks >= DIMENSION_TRANSITION_TIMEOUT) {
            return "transition_timeout";
        }
        return "transition_dimension";
    }
}
