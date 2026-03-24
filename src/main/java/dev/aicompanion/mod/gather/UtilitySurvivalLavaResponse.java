package dev.aicompanion.mod.gather;

import java.util.Locale;
import net.minecraft.util.math.BlockPos;

final class UtilitySurvivalLavaResponse {
    static final int LAVA_DAMAGE_PER_TICK = 4;

    String respondToLava(BlockPos currentPos, boolean hasFireResistance, boolean hasWaterBucket) {
        { String __r = respondToLava(currentPos, hasFireResistance, hasWaterBucket, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String respondToLava(BlockPos currentPos, boolean hasFireResistance, boolean hasWaterBucket, String context, int failureCount) {
        BlockPos safePos = currentPos == null ? BlockPos.ORIGIN : currentPos;
        String action;
        if (hasFireResistance) {
            action = "escape";
        } else if (hasWaterBucket) {
            action = "water";
        } else {
            action = "roll";
        }
        String normalizedContext = normalize(context);
        return "survival:lava:pos=" + safePos.getX() + "," + safePos.getY() + "," + safePos.getZ()
            + ":action=" + action
            + ":dpt=" + LAVA_DAMAGE_PER_TICK
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + lavaMode(normalizedContext, action)
            + ":focus=" + lavaFocus(normalizedContext, hasFireResistance, hasWaterBucket);
    }

    private String lavaMode(String context, String action) {
        if (!"roll".equals(action) || containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "escape";
    }

    private String lavaFocus(String context, boolean hasFireResistance, boolean hasWaterBucket) {
        if (hasFireResistance) {
            return "resistance";
        }
        if (hasWaterBucket) {
            return "water";
        }
        if (containsAny(context, "lava", "fire")) {
            return "fire";
        }
        return "escape";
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
