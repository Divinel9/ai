package dev.aicompanion.mod.gather;

import java.util.Locale;
import net.minecraft.util.math.BlockPos;

final class UtilitySurvivalEvokerResponse {
    static final double EVOKER_FANG_RANGE = 16.0D;

    String respondToEvoker(BlockPos evokerPos, BlockPos companionPos, boolean hasTotem) {
        { String __r = respondToEvoker(evokerPos, companionPos, hasTotem, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String respondToEvoker(BlockPos evokerPos, BlockPos companionPos, boolean hasTotem, String context, int failureCount) {
        BlockPos safeEvokerPos = evokerPos == null ? BlockPos.ORIGIN : evokerPos;
        BlockPos safeCompanionPos = companionPos == null ? BlockPos.ORIGIN : companionPos;
        double dx = safeEvokerPos.getX() - safeCompanionPos.getX();
        double dz = safeEvokerPos.getZ() - safeCompanionPos.getZ();
        double distance = Math.sqrt(dx * dx + dz * dz);
        String action = hasTotem ? "push_evoker" : (distance <= EVOKER_FANG_RANGE ? "side_step" : "close_gap");
        String normalizedContext = normalize(context);
        return "survival:evoker:distance=" + round(distance)
            + ":action=" + action
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + threatMode(normalizedContext, action)
            + ":focus=" + threatFocus(normalizedContext, hasTotem);
    }

    private double round(double value) {
        return Math.round(value * 10.0D) / 10.0D;
    }

    private String threatMode(String context, String action) {
        if ("side_step".equals(action) || containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "engage";
    }

    private String threatFocus(String context, boolean hasTotem) {
        if (hasTotem) {
            return "totem";
        }
        if (containsAny(context, "fang", "evoker", "raid")) {
            return "caster";
        }
        return "spacing";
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
