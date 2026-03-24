package dev.aicompanion.mod.gather;

import java.util.Locale;
import net.minecraft.util.math.BlockPos;

final class UtilitySurvivalCreeperDistance {
    static final double CREEPER_SAFE_DISTANCE = 5.0D;
    static final double CHARGED_CREEPER_SAFE_DISTANCE = 10.0D;

    String maintainDistance(BlockPos creeperPos, BlockPos companionPos) {
        { String __r = maintainDistance(creeperPos, companionPos, false, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String maintainDistance(BlockPos creeperPos, BlockPos companionPos, boolean charged) {
        { String __r = maintainDistance(creeperPos, companionPos, charged, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String maintainDistance(BlockPos creeperPos, BlockPos companionPos, boolean charged, String context, int failureCount) {
        BlockPos safeCreeperPos = creeperPos == null ? BlockPos.ORIGIN : creeperPos;
        BlockPos safeCompanionPos = companionPos == null ? BlockPos.ORIGIN : companionPos;
        double dx = safeCreeperPos.getX() - safeCompanionPos.getX();
        double dz = safeCreeperPos.getZ() - safeCompanionPos.getZ();
        double distance = Math.sqrt(dx * dx + dz * dz);
        double required = charged ? CHARGED_CREEPER_SAFE_DISTANCE : CREEPER_SAFE_DISTANCE;
        String normalizedContext = normalize(context);
        return "survival:creeper:distance="
            + Math.round(distance * 10.0D) / 10.0D
            + ":safe="
            + (distance >= required)
            + ":pressure="
            + Math.max(0, failureCount)
            + ":mode="
            + creeperMode(normalizedContext, distance >= required)
            + ":focus="
            + creeperFocus(normalizedContext, charged);
    }

    private String creeperMode(String context, boolean safe) {
        if (!safe || containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "distance";
    }

    private String creeperFocus(String context, boolean charged) {
        if (charged) {
            return "charged";
        }
        if (containsAny(context, "raid", "hostile", "explosion")) {
            return "blast";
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
