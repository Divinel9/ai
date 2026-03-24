package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.combat.strategy.ThreatPressureAnalyzer;
import java.util.Locale;
import net.minecraft.util.math.BlockPos;

final class UtilitySurvivalWitchDodge {
    static final double WITCH_POTION_RANGE = 10.0D;
    private static final ThreatPressureAnalyzer PRESSURE_ANALYZER = new ThreatPressureAnalyzer();

    String planWitchDodge(BlockPos witchPos, BlockPos companionPos) {
        { String __r = planWitchDodgeGroup(witchPos, companionPos, 1, 1, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String planWitchDodgeGroup(BlockPos witchPos, BlockPos companionPos, int witchCount) {
        { String __r = planWitchDodgeGroup(witchPos, companionPos, witchCount, witchCount, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String planWitchDodgeGroup(BlockPos witchPos, BlockPos companionPos, int witchCount, int casterFamilyCount) {
        { String __r = planWitchDodgeGroup(witchPos, companionPos, witchCount, casterFamilyCount, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String planWitchDodgeGroup(BlockPos witchPos, BlockPos companionPos, int witchCount, int casterFamilyCount, String context, int failureCount) {
        BlockPos safeWitchPos = witchPos == null ? BlockPos.ORIGIN : witchPos;
        BlockPos safeCompanionPos = companionPos == null ? BlockPos.ORIGIN : companionPos;
        double dx = safeWitchPos.getX() - safeCompanionPos.getX();
        double dz = safeWitchPos.getZ() - safeCompanionPos.getZ();
        double distance = Math.sqrt(dx * dx + dz * dz);
        int safeCount = Math.max(1, witchCount);
        int safeFamilyCount = Math.max(safeCount, casterFamilyCount);
        ThreatPressureAnalyzer.ThreatPressureProfile profile = PRESSURE_ANALYZER.analyze("witch", safeCount, safeFamilyCount, distance);
        String action = profile.demandsLongRetreat()
            ? "full_reset"
            : safeCount >= 2
                ? (distance <= WITCH_POTION_RANGE ? "hard_disengage" : "flank_wide")
                : (distance <= WITCH_POTION_RANGE ? "widen_gap" : "pressure");
        String normalizedContext = normalize(context);
        return "survival:witch:count=" + safeCount
            + ":distance=" + round(distance)
            + ":action=" + action
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + witchMode(normalizedContext, action)
            + ":focus=" + witchFocus(normalizedContext);
    }

    private double round(double value) {
        return Math.round(value * 10.0D) / 10.0D;
    }

    private String witchMode(String context, String action) {
        if ("full_reset".equals(action) || "hard_disengage".equals(action) || containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "dodge";
    }

    private String witchFocus(String context) {
        if (containsAny(context, "poison", "potion", "witch")) {
            return "debuff";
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
