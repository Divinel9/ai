package dev.aicompanion.mod.gather;

import java.util.Locale;
import net.minecraft.util.math.BlockPos;

final class UtilitySurvivalDrownedTrident {
    static final double DROWNED_TRIDENT_RANGE = 15.0D;

    String respondToDrownedTrident(BlockPos drownedPos, boolean isUnderwater) {
        { String __r = respondToDrownedTrident(drownedPos, isUnderwater, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String respondToDrownedTrident(BlockPos drownedPos, boolean isUnderwater, String context, int failureCount) {
        BlockPos safeDrownedPos = drownedPos == null ? BlockPos.ORIGIN : drownedPos;
        String action = isUnderwater ? "surface" : "sidestep";
        String normalizedContext = normalize(context);
        return "survival:drowned_trident:pos=" + safeDrownedPos.getX() + "," + safeDrownedPos.getY() + "," + safeDrownedPos.getZ()
            + ":action=" + action
            + ":range=" + DROWNED_TRIDENT_RANGE
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + threatMode(normalizedContext, action)
            + ":focus=" + threatFocus(normalizedContext, isUnderwater);
    }

    private String threatMode(String context, String action) {
        if ("surface".equals(action) || containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "dodge";
    }

    private String threatFocus(String context, boolean underwater) {
        if (underwater) {
            return "water";
        }
        if (containsAny(context, "trident", "drowned")) {
            return "projectile";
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
