package dev.aicompanion.mod.gather;

import java.util.Locale;
import net.minecraft.util.math.BlockPos;

final class UtilitySurvivalZombieSiege {
    static final int SIEGE_MIN_ZOMBIES = 10;

    String handleZombieSiege(int zombieCount, BlockPos villageCenter, boolean isNight) {
        { String __r = handleZombieSiege(zombieCount, villageCenter, isNight, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String handleZombieSiege(int zombieCount, BlockPos villageCenter, boolean isNight, String context, int failureCount) {
        int safeZombieCount = Math.max(0, zombieCount);
        BlockPos safeVillageCenter = villageCenter == null ? BlockPos.ORIGIN : villageCenter;
        String action = safeZombieCount >= SIEGE_MIN_ZOMBIES && isNight ? "fortify" : "patrol";
        String normalizedContext = normalize(context);
        return "survival:zombie_siege:count=" + safeZombieCount
            + ":action=" + action
            + ":center=" + safeVillageCenter.getX() + "," + safeVillageCenter.getY() + "," + safeVillageCenter.getZ()
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + threatMode(normalizedContext, action)
            + ":focus=" + threatFocus(normalizedContext, isNight);
    }

    private String threatMode(String context, String action) {
        if ("fortify".equals(action) || containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "patrol";
    }

    private String threatFocus(String context, boolean isNight) {
        if (isNight) {
            return "night";
        }
        if (containsAny(context, "zombie", "siege", "village")) {
            return "defense";
        }
        return "patrol";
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
