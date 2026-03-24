package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.combat.strategy.ThreatPressureAnalyzer;
import java.util.Locale;
import net.minecraft.util.math.BlockPos;

final class UtilitySurvivalPillagerResponse {
    static final double PILLAGER_CROSSBOW_RANGE = 15.0D;
    private static final ThreatPressureAnalyzer PRESSURE_ANALYZER = new ThreatPressureAnalyzer();

    String respondToPillager(BlockPos pillagerPos, BlockPos companionPos, boolean hasShield) {
        { String __r = respondToPillagerGroup(pillagerPos, companionPos, 1, 1, hasShield, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String respondToPillagerGroup(BlockPos pillagerPos, BlockPos companionPos, int pillagerCount, boolean hasShield) {
        { String __r = respondToPillagerGroup(pillagerPos, companionPos, pillagerCount, pillagerCount, hasShield, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String respondToPillagerGroup(BlockPos pillagerPos, BlockPos companionPos, int pillagerCount, int raiderFamilyCount, boolean hasShield) {
        { String __r = respondToPillagerGroup(pillagerPos, companionPos, pillagerCount, raiderFamilyCount, hasShield, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String respondToPillagerGroup(BlockPos pillagerPos, BlockPos companionPos, int pillagerCount, int raiderFamilyCount, boolean hasShield, String context, int failureCount) {
        BlockPos safePillagerPos = pillagerPos == null ? BlockPos.ORIGIN : pillagerPos;
        BlockPos safeCompanionPos = companionPos == null ? BlockPos.ORIGIN : companionPos;
        double dx = safePillagerPos.getX() - safeCompanionPos.getX();
        double dz = safePillagerPos.getZ() - safeCompanionPos.getZ();
        double distance = Math.sqrt(dx * dx + dz * dz);
        int safeCount = Math.max(1, pillagerCount);
        int safeFamilyCount = Math.max(safeCount, raiderFamilyCount);
        ThreatPressureAnalyzer.ThreatPressureProfile profile = PRESSURE_ANALYZER.analyze("pillager", safeCount, safeFamilyCount, distance);
        String action = hasShield
            ? (profile.needsCover() ? "take_cover" : safeCount >= 2 ? "shield_wall" : "raise_shield")
            : (profile.demandsLongRetreat() ? "hard_cover" : distance <= PILLAGER_CROSSBOW_RANGE || safeCount >= 2 ? "break_line" : "pressure");
        String normalizedContext = normalize(context);
        return "survival:pillager:count=" + safeCount
            + ":distance=" + round(distance)
            + ":action=" + action
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + threatMode(normalizedContext, action)
            + ":focus=" + threatFocus(normalizedContext, hasShield);
    }

    private double round(double value) {
        return Math.round(value * 10.0D) / 10.0D;
    }

    private String threatMode(String context, String action) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        if ("hard_cover".equals(action) || "take_cover".equals(action) || "break_line".equals(action)) {
            return "cover";
        }
        return "engage";
    }

    private String threatFocus(String context, boolean hasShield) {
        if (hasShield) {
            return "shield";
        }
        if (containsAny(context, "pillager", "crossbow", "raid")) {
            return "projectile";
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
