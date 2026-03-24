package dev.aicompanion.mod.gather;

import java.util.Locale;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

final class UtilitySurvivalDrowningPrevention {
    static final int AIR_WARNING_THRESHOLD = 60;

    String preventDrowning(int airSupply, BlockPos currentPos, ServerWorld world) {
        { String __r = preventDrowning(airSupply, currentPos, world, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String preventDrowning(int airSupply, BlockPos currentPos, ServerWorld world, String context, int failureCount) {
        int safeAirSupply = Math.max(0, airSupply);
        BlockPos safePos = currentPos == null ? BlockPos.ORIGIN : currentPos;
        String action = safeAirSupply <= AIR_WARNING_THRESHOLD ? "surface" : "monitor";
        String normalizedContext = normalize(context);
        return "survival:drowning:air=" + safeAirSupply
            + ":action=" + action
            + ":pos=" + safePos.getX() + "," + safePos.getY() + "," + safePos.getZ()
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + drowningMode(normalizedContext, safeAirSupply)
            + ":focus=" + drowningFocus(normalizedContext);
    }

    private String drowningMode(String context, int airSupply) {
        if (airSupply <= AIR_WARNING_THRESHOLD || containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "monitor";
    }

    private String drowningFocus(String context) {
        if (containsAny(context, "water", "drown", "surface")) {
            return "surface";
        }
        return "air";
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
