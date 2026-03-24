package dev.aicompanion.mod.gather;

import java.util.Locale;
import net.minecraft.util.math.BlockPos;

final class UtilitySurvivalRavagerResponse {
    static final double RAVAGER_CHARGE_RANGE = 12.0D;

    String respondToRavager(BlockPos ravagerPos, double companionHealth) {
        { String __r = respondToRavager(ravagerPos, companionHealth, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String respondToRavager(BlockPos ravagerPos, double companionHealth, String context, int failureCount) {
        BlockPos safeRavagerPos = ravagerPos == null ? BlockPos.ORIGIN : ravagerPos;
        String action = companionHealth <= 14.0D ? "hard_retreat" : "sidestep";
        String normalizedContext = normalize(context);
        return "survival:ravager:pos=" + safeRavagerPos.getX() + "," + safeRavagerPos.getY() + "," + safeRavagerPos.getZ()
            + ":action=" + action
            + ":range=" + RAVAGER_CHARGE_RANGE
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + ravagerMode(normalizedContext, action)
            + ":focus=" + ravagerFocus(normalizedContext);
    }

    private String ravagerMode(String context, String action) {
        if ("hard_retreat".equals(action) || containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "dodge";
    }

    private String ravagerFocus(String context) {
        if (containsAny(context, "raid", "ravager", "charge")) {
            return "charge";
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
