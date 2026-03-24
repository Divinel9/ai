package dev.aicompanion.mod.gather;

import java.util.Locale;
import net.minecraft.util.math.BlockPos;

final class UtilitySurvivalBlazeDodge {
    static final double BLAZE_FIREBALL_RANGE = 16.0D;

    String planBlazeDodge(BlockPos blazePos, BlockPos companionPos, boolean hasFireResist) {
        { String __r = planBlazeDodge(blazePos, companionPos, hasFireResist, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String planBlazeDodge(BlockPos blazePos, BlockPos companionPos, boolean hasFireResist, String context, int failureCount) {
        BlockPos safeBlazePos = blazePos == null ? BlockPos.ORIGIN : blazePos;
        BlockPos safeCompanionPos = companionPos == null ? BlockPos.ORIGIN : companionPos;
        double dx = safeBlazePos.getX() - safeCompanionPos.getX();
        double dz = safeBlazePos.getZ() - safeCompanionPos.getZ();
        double distance = Math.sqrt(dx * dx + dz * dz);
        String action = hasFireResist ? "advance" : (distance <= BLAZE_FIREBALL_RANGE ? "strafe" : "cover");
        String normalizedContext = normalize(context);
        return "survival:blaze:distance=" + round(distance)
            + ":action=" + action
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + blazeMode(normalizedContext, action)
            + ":focus=" + blazeFocus(normalizedContext, hasFireResist);
    }

    private double round(double value) {
        return Math.round(value * 10.0D) / 10.0D;
    }

    private String blazeMode(String context, String action) {
        if ("cover".equals(action) || containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "strafe".equals(action) ? "dodge" : "advance";
    }

    private String blazeFocus(String context, boolean hasFireResist) {
        if (hasFireResist) {
            return "resistance";
        }
        if (containsAny(context, "nether", "fire", "blaze")) {
            return "fire";
        }
        return "movement";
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
