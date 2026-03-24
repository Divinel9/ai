package dev.aicompanion.mod.gather;

import java.util.Locale;
import net.minecraft.util.math.BlockPos;

final class UtilitySurvivalSilverfishSwarm {
    static final int SILVERFISH_SWARM_THRESHOLD = 5;

    String respondToSilverfishSwarm(int count, BlockPos swarmCenter) {
        { String __r = respondToSilverfishSwarm(count, swarmCenter, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String respondToSilverfishSwarm(int count, BlockPos swarmCenter, String context, int failureCount) {
        BlockPos safeSwarmCenter = swarmCenter == null ? BlockPos.ORIGIN : swarmCenter;
        String action = count >= SILVERFISH_SWARM_THRESHOLD ? "sweep_attack" : "focus_fire";
        String normalizedContext = normalize(context);
        return "survival:silverfish:count=" + Math.max(0, count)
            + ":action=" + action
            + ":center=" + safeSwarmCenter.getX() + "," + safeSwarmCenter.getY() + "," + safeSwarmCenter.getZ()
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + threatMode(normalizedContext, action)
            + ":focus=" + threatFocus(normalizedContext);
    }

    private String threatMode(String context, String action) {
        if ("sweep_attack".equals(action) || containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "clear";
    }

    private String threatFocus(String context) {
        if (containsAny(context, "silverfish", "swarm", "infest")) {
            return "swarm";
        }
        return "cleanup";
    }

    private boolean containsAny(String value, String... needles) {
        if (value == null || value.isBlank() || needles == null || needles.length == 0) {
            return false;
        }
        for (String needle : needles) {
            if (needle != null && !needle.isBlank() && value.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "survival" : value.toLowerCase(Locale.ROOT);
    }
}
