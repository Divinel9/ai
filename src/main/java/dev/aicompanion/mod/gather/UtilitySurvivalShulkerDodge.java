package dev.aicompanion.mod.gather;

import java.util.Locale;
import net.minecraft.util.math.BlockPos;

final class UtilitySurvivalShulkerDodge {
    static final int SHULKER_LEVITATION_DURATION = 200;

    String planShulkerDodge(BlockPos shulkerPos, BlockPos companionPos) {
        { String __r = planShulkerDodge(shulkerPos, companionPos, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String planShulkerDodge(BlockPos shulkerPos, BlockPos companionPos, String context, int failureCount) {
        BlockPos safeShulkerPos = shulkerPos == null ? BlockPos.ORIGIN : shulkerPos;
        BlockPos safeCompanionPos = companionPos == null ? BlockPos.ORIGIN : companionPos;
        double dx = safeShulkerPos.getX() - safeCompanionPos.getX();
        double dz = safeShulkerPos.getZ() - safeCompanionPos.getZ();
        double distance = Math.sqrt(dx * dx + dz * dz);
        String normalizedContext = normalize(context);
        return "survival:shulker:distance=" + round(distance)
            + ":levitation=" + SHULKER_LEVITATION_DURATION
            + ":action=zigzag"
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + threatMode(normalizedContext)
            + ":focus=" + threatFocus(normalizedContext);
    }

    private double round(double value) {
        return Math.round(value * 10.0D) / 10.0D;
    }

    private String threatMode(String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "dodge";
    }

    private String threatFocus(String context) {
        if (containsAny(context, "shulker", "levitation")) {
            return "levitation";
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
