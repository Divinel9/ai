package dev.aicompanion.mod.gather;

import java.util.Locale;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

final class UtilitySurvivalSpiderAmbush {
    static final int SPIDER_CLIMB_DETECT_HEIGHT = 3;

    String detectSpiderAmbush(BlockPos currentPos, ServerWorld world) {
        { String __r = detectSpiderAmbush(currentPos, world, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String detectSpiderAmbush(BlockPos currentPos, ServerWorld world, String context, int failureCount) {
        BlockPos safeCurrentPos = currentPos == null ? BlockPos.ORIGIN : currentPos;
        String normalizedContext = normalize(context);
        return "survival:spider_ambush:pos=" + safeCurrentPos.getX() + "," + safeCurrentPos.getY() + "," + safeCurrentPos.getZ()
            + ":height=" + SPIDER_CLIMB_DETECT_HEIGHT
            + ":action=scan_above"
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + threatMode(normalizedContext)
            + ":focus=" + threatFocus(normalizedContext);
    }

    private String threatMode(String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "scan";
    }

    private String threatFocus(String context) {
        if (containsAny(context, "spider", "climb", "ambush")) {
            return "ceiling";
        }
        return "detection";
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
