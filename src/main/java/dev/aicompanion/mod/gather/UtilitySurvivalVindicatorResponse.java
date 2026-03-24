package dev.aicompanion.mod.gather;

import java.util.Locale;
import net.minecraft.util.math.BlockPos;

final class UtilitySurvivalVindicatorResponse {
    static final double VINDICATOR_DAMAGE = 13.0D;

    String respondToVindicator(BlockPos vindicatorPos, double companionHealth, boolean hasShield) {
        { String __r = respondToVindicator(vindicatorPos, companionHealth, hasShield, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String respondToVindicator(BlockPos vindicatorPos, double companionHealth, boolean hasShield, String context, int failureCount) {
        BlockPos safePos = vindicatorPos == null ? BlockPos.ORIGIN : vindicatorPos;
        String action = hasShield ? "block_counter" : (companionHealth <= VINDICATOR_DAMAGE ? "retreat" : "kite");
        String normalizedContext = normalize(context);
        return "survival:vindicator:pos=" + safePos.getX() + "," + safePos.getY() + "," + safePos.getZ()
            + ":action=" + action
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + vindicatorMode(normalizedContext, action)
            + ":focus=" + vindicatorFocus(normalizedContext, hasShield);
    }

    private String vindicatorMode(String context, String action) {
        if ("retreat".equals(action) || containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "engage";
    }

    private String vindicatorFocus(String context, boolean hasShield) {
        if (hasShield) {
            return "shield";
        }
        if (containsAny(context, "raid", "axe", "vindicator")) {
            return "melee";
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
